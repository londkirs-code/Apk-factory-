package com.londkirs.barcodia.model

import com.londkirs.barcodia.model.BarcodeType.*
import zxingcpp.BarcodeReader

object ReaderFormats {
    fun fromReader(format: BarcodeReader.Format): BarcodeType? = when (format) {
        BarcodeReader.Format.QR_CODE -> QR_CODE
        BarcodeReader.Format.MICRO_QR_CODE -> MICRO_QR
        BarcodeReader.Format.RMQR_CODE -> RMQR
        BarcodeReader.Format.AZTEC -> AZTEC
        BarcodeReader.Format.DATA_MATRIX -> DATA_MATRIX
        BarcodeReader.Format.PDF_417 -> PDF_417
        BarcodeReader.Format.MAXICODE -> MAXICODE
        BarcodeReader.Format.EAN_13 -> EAN_13
        BarcodeReader.Format.EAN_8 -> EAN_8
        BarcodeReader.Format.UPC_A -> UPC_A
        BarcodeReader.Format.UPC_E -> UPC_E
        BarcodeReader.Format.CODE_128 -> CODE_128
        BarcodeReader.Format.CODE_39 -> CODE_39
        BarcodeReader.Format.CODE_93 -> CODE_93
        BarcodeReader.Format.CODABAR -> CODABAR
        BarcodeReader.Format.ITF -> ITF
        BarcodeReader.Format.DATA_BAR -> DATA_BAR
        BarcodeReader.Format.DATA_BAR_EXPANDED -> DATA_BAR_EXPANDED
        BarcodeReader.Format.DATA_BAR_LIMITED -> DATA_BAR_LIMITED
        BarcodeReader.Format.DX_FILM_EDGE -> DX_FILM_EDGE
            else -> null
        }

    fun toReader(type: BarcodeType): BarcodeReader.Format = when (type) {
            QR_CODE -> BarcodeReader.Format.QR_CODE
            MICRO_QR -> BarcodeReader.Format.MICRO_QR_CODE
            RMQR -> BarcodeReader.Format.RMQR_CODE
            AZTEC -> BarcodeReader.Format.AZTEC
            DATA_MATRIX -> BarcodeReader.Format.DATA_MATRIX
            PDF_417 -> BarcodeReader.Format.PDF_417
            MAXICODE -> BarcodeReader.Format.MAXICODE
            EAN_13 -> BarcodeReader.Format.EAN_13
            EAN_8 -> BarcodeReader.Format.EAN_8
            UPC_A -> BarcodeReader.Format.UPC_A
            UPC_E -> BarcodeReader.Format.UPC_E
            CODE_128 -> BarcodeReader.Format.CODE_128
            CODE_39 -> BarcodeReader.Format.CODE_39
            CODE_93 -> BarcodeReader.Format.CODE_93
            CODABAR -> BarcodeReader.Format.CODABAR
            ITF -> BarcodeReader.Format.ITF
            DATA_BAR -> BarcodeReader.Format.DATA_BAR
            DATA_BAR_EXPANDED -> BarcodeReader.Format.DATA_BAR_EXPANDED
            DATA_BAR_LIMITED -> BarcodeReader.Format.DATA_BAR_LIMITED
            DX_FILM_EDGE -> BarcodeReader.Format.DX_FILM_EDGE
        }

}
