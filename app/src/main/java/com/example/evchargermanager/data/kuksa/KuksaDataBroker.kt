package com.example.evchargermanager.data.kuksa

import android.util.Log
import io.grpc.ManagedChannel
import io.grpc.ManagedChannelBuilder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.eclipse.kuksa.connectivity.databroker.DataBrokerConnection
import org.eclipse.kuksa.connectivity.databroker.DataBrokerConnector
import org.eclipse.kuksa.connectivity.databroker.v2.request.ActuateRequestV2
import org.eclipse.kuksa.connectivity.databroker.v2.request.SubscribeRequestV2
import org.eclipse.kuksa.model.TimeoutConfig
import org.eclipse.kuksa.proto.v2.Types

private const val TAG = "KuksaDataBroker"

/**
 * Singurul loc din aplicatie care vorbeste cu KUKSA Databroker (gRPC, API kuksa.val.v2).
 * Restul stratului data primeste doar valori, fara sa stie de gRPC.
 *
 * Fara TLS si fara token: potrivit doar pentru Databroker-ul local pornit cu --insecure.
 */
class KuksaDataBroker(
    private val host: String,
    private val port: Int,
) {
    private val mutex = Mutex()
    private var channel: ManagedChannel? = null
    private var connection: DataBrokerConnection? = null

    private val _connected = MutableStateFlow(false)

    /**
     * True cat timp sosesc date de la masina, false daca nu a venit nimic de [NO_DATA_DISCONNECTED_MILLIS]
     * (broker oprit, legatura cazuta sau masina/simulatorul oprit). Simulatorul publica o data pe
     * secunda, deci tacerea inseamna ca legatura lipseste. Se actualizeaza cat timp cineva urmareste [observe].
     */
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    /**
     * Valorile curente ale semnalelor [paths], emise din nou la fiecare schimbare.
     * Brokerul trimite la inceput toate valorile, apoi doar ce s-a schimbat; aici se aduna
     * intr-o singura harta. Daca legatura cade, se reconecteaza singur dupa [RETRY_DELAY_MILLIS].
     */
    fun observe(paths: List<String>): Flow<Map<String, Types.Value>> =
        channelFlow {
            val connection = connection()
            var lastUpdate = System.currentTimeMillis()
            var received = 0

            // Daca brokerul se opreste, abonamentul poate ramane agatat fara nicio eroare.
            // Supraveghem deci datele: fara date un timp -> "deconectat", apoi reconectare.
            launch {
                while (isActive) {
                    delay(WATCHDOG_TICK_MILLIS)
                    val silentFor = System.currentTimeMillis() - lastUpdate
                    if (silentFor > NO_DATA_DISCONNECTED_MILLIS) _connected.value = false
                    if (silentFor > NO_DATA_RECONNECT_MILLIS) {
                        throw IllegalStateException("Niciun mesaj de la Databroker de ${silentFor / 1000} s")
                    }
                }
            }

            connection.kuksaValV2.subscribe(SubscribeRequestV2(paths)).collect { response ->
                lastUpdate = System.currentTimeMillis()
                received++
                // Primul mesaj e doar instantaneul valorilor din broker, care pot fi vechi
                // (de ex. simulatorul e oprit). Abia urmatoarele arata ca masina chiar trimite date.
                if (received > 1) _connected.value = true
                send(response.entriesMap)
            }
            // Abonamentul s-a incheiat fara eroare (brokerul s-a oprit): tot reconectare.
            throw IllegalStateException("Abonamentul la Databroker s-a incheiat")
        }
            .scan(emptyMap<String, Types.Value>()) { current, changed ->
                val next = current.toMutableMap()
                changed.forEach { (path, datapoint) ->
                    // Un semnal fara valoare (inca nepublicat) nu apare in harta.
                    if (datapoint.hasValue()) next[path] = datapoint.value else next.remove(path)
                }
                next
            }
            .retryWhen { cause, _ ->
                Log.w(TAG, "Legatura cu Databroker-ul ($host:$port) a cazut, reincerc", cause)
                _connected.value = false
                reset()
                delay(RETRY_DELAY_MILLIS)
                true
            }

    /**
     * Trimite o comanda unui actuator. Brokerul o paseaza providerului (masina sau simulatorul).
     * Intoarce false daca nu s-a putut, de exemplu cand nu ruleaza niciun provider (UNAVAILABLE).
     */
    suspend fun actuate(path: String, value: Types.Value): Boolean =
        try {
            connection().kuksaValV2.actuate(ActuateRequestV2.fromVssPath(path, value))
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Comanda pentru $path a esuat", e)
            false
        }

    private suspend fun connection(): DataBrokerConnection = mutex.withLock {
        connection ?: run {
            val newChannel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build()
            val connector = DataBrokerConnector(newChannel).apply {
                timeoutConfig = TimeoutConfig(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            }
            // connect() inchide singur canalul daca nu reuseste in timpul dat.
            connector.connect().also {
                Log.i(TAG, "Conectat la Databroker $host:$port")
                channel = newChannel
                connection = it
            }
        }
    }

    private suspend fun reset() = mutex.withLock {
        channel?.shutdownNow()
        channel = null
        connection = null
    }

    private companion object {
        const val CONNECT_TIMEOUT_SECONDS = 5L
        const val RETRY_DELAY_MILLIS = 3_000L
        const val WATCHDOG_TICK_MILLIS = 1_000L
        const val NO_DATA_DISCONNECTED_MILLIS = 5_000L
        const val NO_DATA_RECONNECT_MILLIS = 15_000L
    }
}

// Citirea valorilor gRPC, indiferent de tipul exact trimis de broker.

internal fun Types.Value.asFloat(): Float? = when (typedValueCase) {
    Types.Value.TypedValueCase.FLOAT -> float
    Types.Value.TypedValueCase.DOUBLE -> double.toFloat()
    Types.Value.TypedValueCase.UINT32 -> uint32.toFloat()
    Types.Value.TypedValueCase.INT32 -> int32.toFloat()
    Types.Value.TypedValueCase.UINT64 -> uint64.toFloat()
    Types.Value.TypedValueCase.INT64 -> int64.toFloat()
    else -> null
}

internal fun Types.Value.asBoolean(): Boolean? =
    if (typedValueCase == Types.Value.TypedValueCase.BOOL) bool else null

internal fun stringValue(value: String): Types.Value =
    Types.Value.newBuilder().setString(value).build()

internal fun uint32Value(value: Int): Types.Value =
    Types.Value.newBuilder().setUint32(value).build()
