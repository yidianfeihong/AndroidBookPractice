package com.example.composeTutorial.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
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

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(private val repo: GoodsRepository) : ViewModel() {

    // ① 两个独立输入源
    private val queryFlow = MutableStateFlow("")
    private val onlyInStockFlow = MutableStateFlow(false)

    // ② 只对搜索词做防抖 + 去重
    private val debouncedQuery: Flow<String> = queryFlow
        .debounce(300)
        .distinctUntilChanged()

    // ③ 合并条件 -> ④ 取消旧请求并发新请求 -> ⑤ 转为 StateFlow 给 UI
    val uiState: StateFlow<SearchUiState> = combine(debouncedQuery, onlyInStockFlow) { q, inStock ->
        q to inStock
    }.flatMapLatest { (q, inStock) ->
        flow {
            emit(SearchUiState(isLoading = true))
            val list = withContext(Dispatchers.IO) { repo.search(q, inStock) }
            emit(SearchUiState(isLoading = false, items = list))
        }.catch { e ->
            emit(SearchUiState(isLoading = false, error = e.message))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState()
    )

    fun onQueryChange(newQuery: String) { queryFlow.value = newQuery }
    fun onToggleInStock() { onlyInStockFlow.update { !it } }
}