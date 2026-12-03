package com.agappsproduction.finanziere.protocol

interface IOTransactionDeleteListener {
    fun afterDeletingTransaction(id: Long)
}