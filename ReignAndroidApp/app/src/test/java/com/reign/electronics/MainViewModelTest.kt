package com.reign.electronics

import app.cash.turbine.test
import com.reign.electronics.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialSearchQueryIsBlank() = runTest {
        val viewModel = MainViewModel()
        viewModel.searchQuery.test {
            assertEquals("", awaitItem())
        }
    }

    @Test
    fun testSetSearchQueryUpdatesState() = runTest {
        val viewModel = MainViewModel()
        viewModel.searchQuery.test {
            assertEquals("", awaitItem())
            viewModel.setSearchQuery("Laptop")
            assertEquals("Laptop", awaitItem())
        }
    }
}
