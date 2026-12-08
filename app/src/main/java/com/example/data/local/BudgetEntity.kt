package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.BudgetItem

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val limitRupiah: Long
) {
    fun toDomain(): BudgetItem = BudgetItem(
        id = id,
        categoryId = categoryId,
        limitRupiah = limitRupiah,
        isDemoData = false
    )

    companion object {
        fun fromDomain(item: BudgetItem): BudgetEntity = BudgetEntity(
            id = item.id,
            categoryId = item.categoryId,
            limitRupiah = item.limitRupiah
        )
    }
}
