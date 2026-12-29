package com.jrb.divishare.data.remote.datasource

import com.jrb.divishare.data.remote.ApiRoutes
import com.jrb.divishare.data.remote.PAGE_SIZE
import com.jrb.divishare.data.remote.dto.CreateExpenseRequestDto
import com.jrb.divishare.data.remote.dto.ExpenseDto
import com.jrb.divishare.data.remote.dto.PaginatedResponseDto
import com.jrb.divishare.data.remote.dto.UpdateExpenseRequestDto
import com.jrb.divishare.data.remote.dto.UploadReceiptRequestDto
import com.jrb.divishare.data.remote.ensureSuccess
import com.jrb.divishare.data.remote.fetchAllPages
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class ExpenseRemoteDataSource(private val client: HttpClient) {

    suspend fun getExpenses(groupId: String): List<ExpenseDto> = fetchAllPages { page ->
        client.get(ApiRoutes.expense(groupId)) {
            parameter("page", page)
            parameter("limit", PAGE_SIZE)
            parameter("includeDeleted", false)
        }.ensureSuccess().body<PaginatedResponseDto<ExpenseDto>>()
    }

    /** The last ones that were deleted, the newest first. */
    suspend fun getDeleted(groupId: String): List<ExpenseDto> =
        client.get(ApiRoutes.expensesDeleted(groupId)).ensureSuccess().body()

    suspend fun restore(expenseId: String) {
        client.post(ApiRoutes.expenseRestore(expenseId)).ensureSuccess()
    }

    suspend fun createExpense(request: CreateExpenseRequestDto) {
        client.post(ApiRoutes.EXPENSES) { setBody(request) }.ensureSuccess()
    }

    suspend fun updateExpense(expenseId: String, request: UpdateExpenseRequestDto) {
        client.put(ApiRoutes.expense(expenseId)) { setBody(request) }.ensureSuccess()
    }

    /** The server keeps the picture and sets the address of the receipt on the expense. */
    suspend fun uploadReceipt(request: UploadReceiptRequestDto) {
        client.post(ApiRoutes.MEDIA_RECEIPT_UPLOAD) { setBody(request) }.ensureSuccess()
    }

    suspend fun deleteExpense(expenseId: String) {
        client.delete(ApiRoutes.expense(expenseId)).ensureSuccess()
    }
}