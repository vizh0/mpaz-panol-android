package com.example.mpaz_panol.data.repository

import com.example.mpaz_panol.data.local.dao.ItemDao
import com.example.mpaz_panol.data.local.entity.ItemEntity
import com.example.mpaz_panol.data.remote.EquipoDto
import com.example.mpaz_panol.data.remote.RetrofitClient
import kotlinx.coroutines.flow.Flow

class InventoryRepository(private val itemDao: ItemDao) {
    val allItems: Flow<List<ItemEntity>> = itemDao.getAllItems()

    suspend fun insertItem(item: ItemEntity) {
        itemDao.insertItem(item)
        try {
            RetrofitClient.equiposApi.crearEquipo(
                EquipoDto(
                    nombre = item.name,
                    marca = item.category,
                    modelo = item.location,
                    stockTotal = item.totalStock,
                    estado = item.status
                )
            )
        } catch (_: Exception) { }
    }

    suspend fun syncEquipos() {
        try {
            val response = RetrofitClient.equiposApi.getEquipos()
            android.util.Log.d("SYNC_API", "HTTP ${response.code()} - Equipos recibidos: ${response.body()?.size}")
            if (response.isSuccessful) {
                val equiposRemotos = response.body() ?: emptyList()
                equiposRemotos.forEach { dto ->
                    itemDao.insertItem(
                        ItemEntity(
                            id = dto.id?.toInt() ?: 0,
                            name = dto.nombre,
                            description = "${dto.marca ?: ""} ${dto.modelo ?: ""}".trim(),
                            category = dto.marca ?: "Genérica",
                            totalStock = dto.stockTotal ?: 1,
                            availableStock = dto.stockTotal ?: 1,
                            status = dto.estado ?: "Disponible",
                            location = dto.modelo ?: "Estándar"
                        )
                    )
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SYNC_API", "Error al sincronizar equipos: ${e.message}")
        }
    }

    suspend fun updateItem(item: ItemEntity) {
        itemDao.updateItem(item)
        try {
            if (item.id > 0) {
                RetrofitClient.equiposApi.actualizarEquipo(
                    item.id.toLong(),
                    EquipoDto(
                        id = item.id.toLong(),
                        nombre = item.name,
                        marca = item.category,
                        modelo = item.location,
                        stockTotal = item.totalStock,
                        estado = item.status
                    )
                )
            }
        } catch (_: Exception) { }
    }

    suspend fun deleteItem(item: ItemEntity) {
        itemDao.deleteItem(item)
        try {
            if (item.id > 0) {
                RetrofitClient.equiposApi.eliminarEquipo(item.id.toLong())
            }
        } catch (_: Exception) { }
    }
}