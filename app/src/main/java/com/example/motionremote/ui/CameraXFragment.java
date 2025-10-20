package com.example.motionremote.ui;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleOwner;

import com.example.motionremote.databinding.FragmentCameraxBinding;
import com.example.motionremote.ml.HandGestureAnalyzer;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CameraXFragment extends Fragment {
    private FragmentCameraxBinding binding;
    private ExecutorService analysisExecutor;
    private ProcessCameraProvider cameraProvider;
    private Preview preview;
    private ImageAnalysis analysis;
    private HandGestureAnalyzer analyzer;
    private int currentLensFacing = CameraSelector.LENS_FACING_FRONT;
    private boolean cameraActive = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCameraxBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        analysisExecutor = Executors.newSingleThreadExecutor(r -> new Thread(r, "CameraAnalysis"));

        binding.btnToggleCamera.setOnClickListener(v -> {
            if (cameraActive) {
                stopCamera();
            } else {
                cameraActive = true;
                startCamera();
            }
        });

        binding.btnSwitchCamera.setOnClickListener(v -> {
            currentLensFacing = (currentLensFacing == CameraSelector.LENS_FACING_FRONT)
                    ? CameraSelector.LENS_FACING_BACK
                    : CameraSelector.LENS_FACING_FRONT;
            updateLensChip();
            if (cameraActive) {
                rebindUseCases();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (cameraActive) startCamera();
    }

    @Override
    public void onPause() {
        super.onPause();
        // Liberar cámara cuando el fragmento no está visible
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
    }

    private void startCamera() {
        Context context = requireContext();
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(context);
        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();
                bindUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Log.e("CameraXFragment", "Error obteniendo CameraProvider", e);
            }
        }, ContextCompat.getMainExecutor(context));
    }

    private void bindUseCases(@NonNull ProcessCameraProvider cameraProvider) {
        cameraProvider.unbindAll();
        preview = new Preview.Builder().build();
        preview.setSurfaceProvider(binding.previewView.getSurfaceProvider());

        analysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();
        analyzer = new HandGestureAnalyzer(requireContext());
        analysis.setAnalyzer(analysisExecutor, analyzer);

        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(currentLensFacing)
                .build();

        cameraProvider.bindToLifecycle((LifecycleOwner) this, cameraSelector, preview, analysis);
        cameraActive = true;
        updateUiForCameraState();
        updateLensChip();
    }

    private void rebindUseCases() {
        if (cameraProvider == null) return;
        try {
            bindUseCases(cameraProvider);
        } catch (Exception e) {
            Log.e("CameraXFragment", "Error re-enlazando use cases", e);
        }
    }

    private void stopCamera() {
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
        cameraActive = false;
        updateUiForCameraState();
    }

    private void updateUiForCameraState() {
        if (binding == null) return;
        binding.btnToggleCamera.setText(cameraActive ? "Apagar" : "Encender");
        binding.chipDetection.setText(cameraActive ? "Detección: ON" : "Detección: OFF");
    }

    private void updateLensChip() {
        if (binding == null) return;
        String txt = (currentLensFacing == CameraSelector.LENS_FACING_FRONT) ? "Cámara frontal" : "Cámara trasera";
        binding.chipLens.setText(txt);
    }
}


