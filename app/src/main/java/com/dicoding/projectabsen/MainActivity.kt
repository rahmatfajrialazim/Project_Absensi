package com.dicoding.projectabsen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppAbsensi()
                }
            }
        }
    }
}

@Composable
fun AppAbsensi() {
    val absenViewModel: AbsenViewModel = viewModel()
    val dataBulanIni = absenViewModel.dataAbsenSebulan
    val context = LocalContext.current

    var halamanAktif by remember { mutableStateOf("dashboard") }
    var karyawanTerpilih by remember { mutableStateOf("") }

    val daftarKaryawan = listOf("Ican", "Inka", "Bojo", "Yushar", "Pimen", "Hafiz")

    if (halamanAktif == "dashboard") {
        LayarDashboard(
            daftarKaryawan = daftarKaryawan,
            dataAbsenMap = dataBulanIni,
            onKaryawanClick = { nama ->
                karyawanTerpilih = nama
                halamanAktif = "detail"
            },
            onRefreshClick = {
                absenViewModel.refreshDataManual(context)
            }
        )
    } else {
        val tanggalHariIni = TimeUtils.getCurrentDate()
        val dataKaryawanHariIni = dataBulanIni[tanggalHariIni]?.get(karyawanTerpilih.lowercase())

        LayarDetailKaryawan(
            namaKaryawan = karyawanTerpilih,
            dataAbsenSaatIni = dataKaryawanHariIni,
            onAbsenClicked = { dataUpdate ->
                absenViewModel.simpanDataAbsen(context, karyawanTerpilih, dataUpdate)
                halamanAktif = "dashboard"
            },
            onBackClick = {
                halamanAktif = "dashboard"
            }
        )
    }
}

fun getNamaBulan(bulanAngka: String): String {
    return when (bulanAngka) {
        "01" -> "Januari"; "02" -> "Februari"; "03" -> "Maret"
        "04" -> "April"; "05" -> "Mei"; "06" -> "Juni"
        "07" -> "Juli"; "08" -> "Agustus"; "09" -> "September"
        "10" -> "Oktober"; "11" -> "November"; "12" -> "Desember"
        else -> ""
    }
}

// --- HALAMAN 1: DASHBOARD (UI PROFESIONAL GOJEK STYLE) ---
@OptIn(ExperimentalMaterialApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LayarDashboard(
    daftarKaryawan: List<String>,
    dataAbsenMap: Map<String, Map<String, AbsenData>>,
    onKaryawanClick: (String) -> Unit,
    onRefreshClick: () -> Unit
) {
    val bulanIniString = TimeUtils.getCurrentMonth()
    val tahunIniString = TimeUtils.getCurrentYear()
    val namaBulan = getNamaBulan(bulanIniString)
    val context = LocalContext.current

    // Setup Pull-to-Refresh Material 2 (Pasti Berhasil)
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = {
            coroutineScope.launch {
                isRefreshing = true
                onRefreshClick()
                delay(1000) // Kasih efek loading 1 detik biar kerasa meyakinkan
                isRefreshing = false
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Rekapitulasi Absen",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "Bulan $namaBulan $tahunIniString",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    OutlinedButton(
                        onClick = { ExportUtils.exportToWord(context, dataAbsenMap, daftarKaryawan) },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Export", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export", fontSize = 12.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { paddingValues ->

        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .pullRefresh(pullRefreshState) // INI KUNCI BIAR BISA DI-SWIPE KE BAWAH!
        ) {
            // TABEL DENGAN HORIZONTAL & VERTICAL SCROLL
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                TableRowCustom(
                    tanggal = "Tgl",
                    data = emptyList(),
                    isHeader = true,
                    karyawanNames = daftarKaryawan,
                    onKaryawanClick = onKaryawanClick
                )
                HorizontalDivider(color = Color.LightGray, thickness = 1.dp)

                for (tanggal in 1..31) {
                    val hariString = tanggal.toString().padStart(2, '0')
                    val dateKey = "$tahunIniString-$bulanIniString-$hariString"
                    val dataHariItu = dataAbsenMap[dateKey]

                    val listDataBarisIni = daftarKaryawan.map { nama ->
                        dataHariItu?.get(nama.lowercase())
                    }

                    TableRowCustom(
                        tanggal = tanggal.toString(),
                        data = listDataBarisIni,
                        isHeader = false,
                        karyawanNames = daftarKaryawan
                    )
                    HorizontalDivider(color = Color(0xFFF0F0F0), thickness = 1.dp)
                }
            }

            // Indikator Loading Spinner di atas (Ala IG)
            PullRefreshIndicator(
                refreshing = isRefreshing,
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter),
                contentColor = Color(0xFF007AFF),
                backgroundColor = Color.White
            )
        }
    }
}

@Composable
fun TableRowCustom(
    tanggal: String,
    data: List<AbsenData?>,
    isHeader: Boolean,
    karyawanNames: List<String>,
    onKaryawanClick: (String) -> Unit = {}
) {
    Row(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = tanggal,
            modifier = Modifier.width(40.dp),
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            color = if (isHeader) Color.Gray else Color.Black
        )

        VerticalDivider(modifier = Modifier.height(24.dp).padding(horizontal = 8.dp), color = Color.LightGray)

        karyawanNames.forEachIndexed { index, nama ->
            Box(
                modifier = Modifier
                    .width(90.dp)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                if (isHeader) {
                    Surface(
                        color = Color(0xFFF5F5F5),
                        shape = RoundedCornerShape(6.dp),
                        onClick = { onKaryawanClick(nama) }
                    ) {
                        Text(
                            text = nama,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    FormatTeksAbsen(data.getOrNull(index))
                }
            }

            if (index < karyawanNames.size - 1) {
                VerticalDivider(modifier = Modifier.height(24.dp).padding(horizontal = 4.dp), color = Color(0xFFF0F0F0))
            }
        }
    }
}

@Composable
fun FormatTeksAbsen(data: AbsenData?) {
    if (data == null || data.status.isEmpty()) {
        Text(text = "-", fontSize = 12.sp, color = Color.LightGray)
        return
    }

    if (data.status != "Hadir") {
        Text(
            text = data.status,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF757575)
        )
    } else {
        val teksWarniWarni = buildAnnotatedString {
            if (data.isLate) {
                withStyle(style = SpanStyle(color = Color(0xFFE53935), fontWeight = FontWeight.Bold)) {
                    append(data.jamMasuk.replace(":", "."))
                }
            } else {
                append(data.jamMasuk.replace(":", "."))
            }

            append(" - ")

            if (data.jamKeluar.isNotEmpty()) {
                if (data.isPulangCepat) {
                    withStyle(style = SpanStyle(color = Color(0xFFE53935), fontWeight = FontWeight.Bold)) {
                        append(data.jamKeluar.replace(":", "."))
                    }
                } else {
                    append(data.jamKeluar.replace(":", "."))
                }
            } else {
                append("...")
            }
        }

        Text(
            text = teksWarniWarni,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

// --- HALAMAN 2: DETAIL KARYAWAN (PRO UI) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayarDetailKaryawan(
    namaKaryawan: String,
    dataAbsenSaatIni: AbsenData?,
    onAbsenClicked: (AbsenData) -> Unit,
    onBackClick: () -> Unit
) {
    BackHandler { onBackClick() }

    val sudahMasuk = dataAbsenSaatIni?.jamMasuk?.isNotEmpty() == true
    val sudahKeluar = dataAbsenSaatIni?.jamKeluar?.isNotEmpty() == true

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kembali", fontSize = 16.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE3F2FD)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = namaKaryawan.first().toString().uppercase(),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E88E5)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = namaKaryawan.uppercase(),
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.Black
            )

            Text(
                text = "Pilih status kehadiran hari ini",
                fontSize = 14.sp,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 32.dp, top = 4.dp)
            )

            Button(
                onClick = {
                    val waktuSekarang = TimeUtils.getCurrentTime()
                    val telat = TimeUtils.isLate(waktuSekarang)
                    onAbsenClicked(AbsenData(status = "Hadir", jamMasuk = waktuSekarang, isLate = telat))
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !sudahMasuk,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50),
                    disabledContainerColor = Color(0xFFE8F5E9)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Masuk", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (!sudahMasuk) Color.White else Color.Gray)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val waktuSekarang = TimeUtils.getCurrentTime()
                    val pulangCepat = TimeUtils.isPulangCepat(waktuSekarang)
                    val dataUpdate = dataAbsenSaatIni?.copy(
                        jamKeluar = waktuSekarang,
                        isPulangCepat = pulangCepat
                    ) ?: AbsenData()
                    onAbsenClicked(dataUpdate)
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = sudahMasuk && !sudahKeluar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE53935),
                    disabledContainerColor = Color(0xFFFFEBEE)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Keluar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (sudahMasuk && !sudahKeluar) Color.White else Color.Gray)
            }

            Spacer(modifier = Modifier.height(32.dp))
            HorizontalDivider(color = Color(0xFFF0F0F0))
            Spacer(modifier = Modifier.height(24.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    onClick = { onAbsenClicked(AbsenData(status = "Sakit")) },
                    modifier = Modifier.weight(1f).height(50.dp),
                    enabled = !sudahMasuk,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Sakit", fontWeight = FontWeight.SemiBold)
                }

                FilledTonalButton(
                    onClick = { onAbsenClicked(AbsenData(status = "Izin")) },
                    modifier = Modifier.weight(1f).height(50.dp),
                    enabled = !sudahMasuk,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Izin", fontWeight = FontWeight.SemiBold)
                }

                FilledTonalButton(
                    onClick = { onAbsenClicked(AbsenData(status = "Alpa/TK")) },
                    modifier = Modifier.weight(1f).height(50.dp),
                    enabled = !sudahMasuk,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Alpa", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}