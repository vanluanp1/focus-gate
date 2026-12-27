package com.focusgate.app.data.local

import androidx.room.TypeConverter
import com.focusgate.app.domain.model.ActualValueType
import com.focusgate.app.domain.model.CashFlowAnswer
import com.focusgate.app.domain.model.CurrencyCode
import com.focusgate.app.domain.model.DecisionTier
import com.focusgate.app.domain.model.ExtensionReason
import com.focusgate.app.domain.model.IncomeStatus
import com.focusgate.app.domain.model.NecessityAnswer
import com.focusgate.app.domain.model.OutcomeResult
import com.focusgate.app.domain.model.ProjectStatus
import com.focusgate.app.domain.model.ReflectionChoice
import com.focusgate.app.domain.model.SessionStatus
import com.focusgate.app.domain.model.TaskStatus
import com.focusgate.app.domain.model.TriStateAnswer
import com.focusgate.app.domain.model.WorkCategory

class Converters {

    @TypeConverter
    fun fromWorkCategory(value: WorkCategory): String = value.name

    @TypeConverter
    fun toWorkCategory(value: String): WorkCategory =
        runCatching { WorkCategory.valueOf(value) }.getOrDefault(WorkCategory.MAINTENANCE)

    @TypeConverter
    fun fromTaskStatus(value: TaskStatus): String = value.name

    @TypeConverter
    fun toTaskStatus(value: String): TaskStatus =
        runCatching { TaskStatus.valueOf(value) }.getOrDefault(TaskStatus.IN_PROGRESS)

    @TypeConverter
    fun fromProjectStatus(value: ProjectStatus): String = value.name

    @TypeConverter
    fun toProjectStatus(value: String): ProjectStatus =
        runCatching { ProjectStatus.valueOf(value) }.getOrDefault(ProjectStatus.ACTIVE)

    @TypeConverter
    fun fromSessionStatus(value: SessionStatus): String = value.name

    @TypeConverter
    fun toSessionStatus(value: String): SessionStatus =
        runCatching { SessionStatus.valueOf(value) }.getOrDefault(SessionStatus.COMPLETED)

    @TypeConverter
    fun fromOutcomeResult(value: OutcomeResult?): String? = value?.name

    @TypeConverter
    fun toOutcomeResult(value: String?): OutcomeResult? =
        value?.let { runCatching { OutcomeResult.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromActualValueType(value: ActualValueType?): String? = value?.name

    @TypeConverter
    fun toActualValueType(value: String?): ActualValueType? =
        value?.let { runCatching { ActualValueType.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromIncomeStatus(value: IncomeStatus): String = value.name

    @TypeConverter
    fun toIncomeStatus(value: String): IncomeStatus =
        runCatching { IncomeStatus.valueOf(value) }.getOrDefault(IncomeStatus.RECEIVED)

    @TypeConverter
    fun fromCurrencyCode(value: CurrencyCode): String = value.name

    @TypeConverter
    fun toCurrencyCode(value: String): CurrencyCode =
        runCatching { CurrencyCode.valueOf(value) }.getOrDefault(CurrencyCode.VND)

    @TypeConverter
    fun fromReflectionChoice(value: ReflectionChoice?): String? = value?.name

    @TypeConverter
    fun toReflectionChoice(value: String?): ReflectionChoice? =
        value?.let { runCatching { ReflectionChoice.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromExtensionReason(value: ExtensionReason): String = value.name

    @TypeConverter
    fun toExtensionReason(value: String): ExtensionReason =
        runCatching { ExtensionReason.valueOf(value) }.getOrDefault(ExtensionReason.OTHER)

    @TypeConverter
    fun fromCashFlowAnswer(value: CashFlowAnswer): String = value.name

    @TypeConverter
    fun toCashFlowAnswer(value: String): CashFlowAnswer =
        runCatching { CashFlowAnswer.valueOf(value) }.getOrDefault(CashFlowAnswer.UNKNOWN)

    @TypeConverter
    fun fromTriStateAnswer(value: TriStateAnswer): String = value.name

    @TypeConverter
    fun toTriStateAnswer(value: String): TriStateAnswer =
        runCatching { TriStateAnswer.valueOf(value) }.getOrDefault(TriStateAnswer.UNCLEAR)

    @TypeConverter
    fun fromNecessityAnswer(value: NecessityAnswer): String = value.name

    @TypeConverter
    fun toNecessityAnswer(value: String): NecessityAnswer =
        runCatching { NecessityAnswer.valueOf(value) }.getOrDefault(NecessityAnswer.CAN_WAIT)

    @TypeConverter
    fun fromDecisionTier(value: DecisionTier): String = value.name

    @TypeConverter
    fun toDecisionTier(value: String): DecisionTier =
        runCatching { DecisionTier.valueOf(value) }.getOrDefault(DecisionTier.RECONSIDER)
}
