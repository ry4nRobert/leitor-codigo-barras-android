package com.example.soft;

import android.os.Environment;
import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;


import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int CAMERA_PERMISSION_REQUEST = 1001;

    private final List<String> codigosLidos = new ArrayList<>();

    private PreviewView previewView;
    private TextView serialNumberTextView;

    private ExecutorService cameraExecutor;
    private BarcodeScanner scanner;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        previewView = findViewById(R.id.previewView);
        serialNumberTextView = findViewById(R.id.txtSerial);

        Button scanButton = findViewById(R.id.btnScan);
        Button exportButton = findViewById(R.id.btnExport);

        cameraExecutor = Executors.newSingleThreadExecutor();

        // 🔥 SCANNER OTIMIZADO (Code 39 + Code 128)
        BarcodeScannerOptions options =
                new BarcodeScannerOptions.Builder()
                        .setBarcodeFormats(
                                Barcode.FORMAT_CODE_39,
                                Barcode.FORMAT_CODE_128
                        )
                        .build();

        scanner = BarcodeScanning.getClient(options);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_REQUEST
            );
        }

        scanButton.setOnClickListener(v ->
                Toast.makeText(
                        this,
                        "Aponte a câmera para o código de barras",
                        Toast.LENGTH_SHORT
                ).show()
        );

        exportButton.setOnClickListener(v -> exportarParaCSV());
    }

    // ================= CAMERA =================

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                CameraSelector cameraSelector =
                        CameraSelector.DEFAULT_BACK_CAMERA;

                androidx.camera.core.Preview preview =
                        new androidx.camera.core.Preview.Builder().build();

                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // 🔥 RESOLUÇÃO ALTA (ESSENCIAL)
                ImageAnalysis imageAnalysis =
                        new ImageAnalysis.Builder()
                                .setTargetResolution(new Size(1920, 1080))
                                .setBackpressureStrategy(
                                        ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                                )
                                .build();

                imageAnalysis.setAnalyzer(
                        cameraExecutor,
                        this::analyzeImage
                );

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(
                        this,
                        cameraSelector,
                        preview,
                        imageAnalysis
                );

            } catch (Exception e) {
                Log.e("CameraX", "Erro ao iniciar câmera", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    // ================= SCANNER =================

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analyzeImage(ImageProxy imageProxy) {
        if (imageProxy == null || imageProxy.getImage() == null) {
            if (imageProxy != null) imageProxy.close();
            return;
        }

        InputImage image = InputImage.fromMediaImage(
                imageProxy.getImage(),
                imageProxy.getImageInfo().getRotationDegrees()
        );

        scanner.process(image)
                .addOnSuccessListener(barcodes -> {
                    if (barcodes.isEmpty()) return;

                    Barcode barcode = barcodes.get(0);
                    String valor = barcode.getRawValue();

                    if (valor != null && !codigosLidos.contains(valor)) {
                        codigosLidos.add(valor);
                        runOnUiThread(() ->
                                serialNumberTextView.setText(valor)
                        );
                    }
                })
                .addOnFailureListener(e ->
                        Log.e("MLKit", "Erro no scanner", e)
                )
                .addOnCompleteListener(task ->
                        imageProxy.close()
                );
    }

    // ================= EXPORTAÇÃO CSV =================

    private void exportarParaCSV() {
        if (codigosLidos.isEmpty()) {
            Toast.makeText(
                    this,
                    "Nenhum código para exportar",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        try {
            File pasta = new File(
                    Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS
                    ),
                    "exports"
            );

            if (!pasta.exists()) pasta.mkdirs();

            File arquivo = new File(pasta, "codigos_lidos.csv");

            FileWriter writer = new FileWriter(arquivo);
            writer.append("Codigo\n");

            for (String codigo : codigosLidos) {
                writer.append(codigo).append("\n");
            }

            writer.flush();
            writer.close();

            Toast.makeText(
                    this,
                    "Arquivo salvo em:\n" + arquivo.getAbsolutePath(),
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Erro ao salvar: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ================= CICLO DE VIDA =================

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) cameraExecutor.shutdown();
        if (scanner != null) scanner.close();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        if (requestCode == CAMERA_PERMISSION_REQUEST &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            Toast.makeText(
                    this,
                    "Permissão de câmera negada",
                    Toast.LENGTH_SHORT
            ).show();
        }
        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );
    }
}