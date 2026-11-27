package com.enterprise.erp.domain.engine

import com.enterprise.erp.data.local.entity.CurrencyEntity
import com.enterprise.erp.data.local.entity.JournalEntryEntity
import com.enterprise.erp.data.local.entity.JournalEntryLineEntity
import kotlin.math.abs

data class ValidationOutcome(
    val isValid: Boolean,
    val errors: List<String>,
    val totalLocalDebit: Double,
    val totalLocalCredit: Double
)

object AccountingValidationEngine {

    fun validateJournal(
        header: JournalEntryEntity,
        lines: List<JournalEntryLineEntity>,
        currenciesMap: Map<String, CurrencyEntity>
    ): ValidationOutcome {
        val errors = mutableListOf<String>()
        var totalDebit = 0.0
        var totalCredit = 0.0

        if (header.description.isBlank()) {
            errors.add("يجب إدخال البيان العام للسند أو القيد.")
        }

        if (lines.size < 2) {
            errors.add("يجب أن يتكون القيد من طرفين (مدين ودائن) على الأقل.")
        }

        lines.forEachIndexed { index, line ->
            val row = index + 1
            if (line.foreignDebit > 0 && line.foreignCredit > 0) {
                errors.add("السطر ($row): لا يمكن إدخال مبلغ مدين ودائن في نفس السطر.")
            }
            if (line.foreignDebit == 0.0 && line.foreignCredit == 0.0) {
                errors.add("السطر ($row): يجب إدخال مبلغ في الجانب المدين أو الدائن.")
            }

            val currency = currenciesMap[line.currencyCode]
            if (currency != null && !currency.isLocal) {
                currency.minExchangeRate?.let { min ->
                    if (line.exchangeRate < min) {
                        errors.add("السطر ($row): سعر الصرف أقل من الحد الأدنى المسموح ($min).")
                    }
                }
                currency.maxExchangeRate?.let { max ->
                    if (line.exchangeRate > max) {
                        errors.add("السطر ($row): سعر الصرف يتجاوز الحد الأعلى المسموح ($max).")
                    }
                }
            }

            totalDebit += line.foreignDebit * line.exchangeRate
            totalCredit += line.foreignCredit * line.exchangeRate
        }

        if (header.status != "ON_HOLD" && abs(totalDebit - totalCredit) > 0.01) {
            errors.add("القيد غير متوازن! إجمالي المدين (${"%.2f".format(totalDebit)}) لا يساوي إجمالي الدائن (${"%.2f".format(totalCredit)}).")
        }

        return ValidationOutcome(
            isValid = errors.isEmpty(),
            errors = errors,
            totalLocalDebit = totalDebit,
            totalLocalCredit = totalCredit
        )
    }
}
