package com.example.unitpay

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class Profile(
    val id: String,
    @SerialName("full_name")
    val fullName: String,
    val email: String,
    @SerialName("meter_number")
    val meterNumber: String,
    @SerialName("account_number")
    val accountNumber: String
)

@Serializable
data class UnitTransaction(
    val amount: String,
    val date: String,
    val tokenCode: String,
    val unitsBought: Double,
    val oldUnits: Double,
    val newTotalUnits: Double
)
