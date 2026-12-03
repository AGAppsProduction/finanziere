package com.agappsproduction.finanziere.db

import com.agappsproduction.finanziere.model.Category

object CategoriesCache {
    var categoriesList = ArrayList<Category>()
    fun updateCache(categories: ArrayList<Category>) {
        categoriesList = categories
    }

    fun getCategory(id: Long): Category? {
        return categoriesList.firstOrNull { it.id == id }
    }
}