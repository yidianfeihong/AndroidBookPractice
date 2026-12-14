package com.example.composeTutorial.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

enum class OrderTab { ALL, UNPAID, DONE }

data class Order(val id: String, val title: String, val status: OrderTab)

data class OrderListUiState(
    val isLoading: Boolean = false,
    val orders: List<Order> = emptyList(),
    val errorMsg: String? = null
)

class OrderListRepository {
    // 模拟耗时网络请求（你可以先简单写个 delay + 返回假数据，或保留 suspend 签名）
    suspend fun fetchOrders(query: String, tab: OrderTab): List<Order> {
        delay(1000L.milliseconds)
        return listOf()
    }
}

data class OrderInfo(val query: String, val tab: OrderTab, val trigger: Int)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class OrderViewModel(private val repository: OrderListRepository) : ViewModel() {
    private val queryFlow: MutableStateFlow<String> = MutableStateFlow("")
    private val tabFlow = MutableStateFlow(OrderTab.ALL)
    private val refreshTrigger = MutableStateFlow(0)
    private val debouncedQueryFlow = queryFlow
        .debounce(300.milliseconds)
        .distinctUntilChanged()

    val uiState: StateFlow<OrderListUiState> =
        combine(debouncedQueryFlow, tabFlow, refreshTrigger) { query, tab, trigger ->
            OrderInfo(query, tab, trigger)
        }.flatMapLatest {
            flow {
                emit(OrderListUiState(isLoading = true))
                val data = withContext(Dispatchers.IO) {
                    repository.fetchOrders(it.query, it.tab)
                }
                emit(OrderListUiState(isLoading = false, orders = data))
            }.catch { e ->
                emit(OrderListUiState(isLoading = false, errorMsg = e.message))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = OrderListUiState()
        )

    fun onQueryChange(newQuery: String) {
        queryFlow.update { newQuery }
    }

    fun onTabSelected(orderTab: OrderTab) {
        tabFlow.update { orderTab }
    }

    fun retry() {
        refreshTrigger.update { it + 1 }
    }
}
