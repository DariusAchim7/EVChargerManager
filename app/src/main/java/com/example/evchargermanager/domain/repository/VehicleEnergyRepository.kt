package com.example.evchargermanager.domain.repository

import com.example.evchargermanager.domain.model.ChargeSchedule
import com.example.evchargermanager.domain.model.ChargeSession
import kotlinx.coroutines.flow.Flow

/** Sursa datelor despre incarcare. Implementarile traiesc in stratul data. */
interface VehicleEnergyRepository {

    /** Starea incarcarii, emisa din nou la fiecare schimbare. */
    fun observeCharging(): Flow<ChargeSession>

    suspend fun startCharging()

    suspend fun stopCharging()

    suspend fun setChargeLimit(limitPercent: Int)

    /** Programarea incarcarii, emisa din nou la fiecare schimbare. */
    fun observeSchedule(): Flow<ChargeSchedule>

    suspend fun setSchedule(schedule: ChargeSchedule)

    /** True cat timp datele vin de la masina; false cand legatura cu ea lipseste. */
    fun observeConnection(): Flow<Boolean>
}
