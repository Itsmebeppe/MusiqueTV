package com.musiquetv.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.musiquetv.app.data.Source
import com.musiquetv.app.ui.MusicApp
import com.musiquetv.app.ui.MusicViewModel

class MainActivity : ComponentActivity() {

    private val vm: MusicViewModel by viewModels()

    private val audioPermission =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private val askPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        vm.hasStoragePermission = ok
        if (vm.source == Source.LOCAL) vm.load()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vm.hasStoragePermission = checkSelfPermission(audioPermission) == PackageManager.PERMISSION_GRANTED
        setContent {
            MusicApp(vm, onNeedStoragePermission = {
                if (!vm.hasStoragePermission) askPermission.launch(audioPermission)
            })
        }
    }
}
