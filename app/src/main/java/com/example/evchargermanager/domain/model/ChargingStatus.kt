package com.example.evchargermanager.domain.model

/** Starea in care se afla sesiunea de incarcare. */
enum class ChargingStatus {
    CHARGING,
    STOPPED,
    COMPLETED,

    /** Incarcarea s-a oprit singura (cablu sau retea). Diferit de STOPPED, oprit de utilizator. */
    INTERRUPTED,
}
