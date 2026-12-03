package com.example.travel_planning.activity

import com.example.travel_planning.R
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import com.example.travel_planning.ui.PlaceDetailRoute
import com.example.travel_planning.ui.theme.TravelPlanningTheme
import com.example.travel_planning.viewmodel.PlaceDetailViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PlaceDetailActivity : ComponentActivity() {


    private val viewModel: PlaceDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val placeId = intent.getStringExtra("PLACE_ID")
        val isSelectedInitial = intent.getBooleanExtra("IS_SELECTED", false)
        val mode = intent.getStringExtra("MODE") ?: "VIEW"

        viewModel.initData(this, placeId, isSelectedInitial, intent.getStringExtra("DRAFT_ID"))

        setTravelContent(TravelDestination.PlaceDetail) {
            TravelPlanningTheme {
                PlaceDetailRoute(viewModel) { isSelected ->
                    handleBackAction(placeId, isSelected, mode)
                }
            }
        }
    }

    private fun handleBackAction(placeId: String?, isSelected: Boolean, mode: String) {
        if (mode == "SELECTION" && viewModel.isSelectionChanged()) {
            val resultIntent = Intent().apply {
                putExtra("PLACE_ID", placeId)
                putExtra("IS_SELECTED", isSelected)
            }
            setResult(RESULT_OK, resultIntent)
        } else {
            setResult(RESULT_CANCELED)
        }
        finish()
        overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
    }
}