package com.lucasarr.treino

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Conexão Saúde, do Android: é por ele que o Samsung Health recebe e entrega dados. */
object Saude {
    /** Passos de hoje e sono da noite, para a tela inicial. */
    var passos by mutableStateOf<Long?>(null)
        private set
    var sonoMinutos by mutableStateOf<Long?>(null)
        private set
    var ligada by mutableStateOf(false)
        private set
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var ocupada = false

    val permissoes = setOf(
        HealthPermission.getWritePermission(ExerciseSessionRecord::class),
        HealthPermission.getWritePermission(DistanceRecord::class),
        HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
    )

    fun disponivel(context: Context) = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    /** Envia os treinos dos últimos 30 dias e traz o que houver de novo. [pedido] = a pessoa tocou no botão. */
    fun sincronizar(context: Context, pedido: Boolean = false) {
        val app = context.applicationContext
        if (ocupada || !disponivel(app)) return
        ocupada = true
        escopo.launch {
            val feito = runCatching {
                val cliente = HealthConnectClient.getOrCreate(app)
                val dadas = cliente.permissionController.getGrantedPermissions()
                ligada = dadas.any { it in permissoes }
                if (ligada) {
                    // Cada parte por si: uma permissão negada não impede as outras.
                    runCatching { enviar(app, cliente, dadas) }
                    runCatching { trazer(app, cliente, dadas) }
                    runCatching { doDia(cliente, dadas) }
                }
            }
            ocupada = false
            if (pedido) Repositorio.aviso = when {
                feito.isFailure -> "Não deu para sincronizar com o Conexão Saúde."
                ligada -> "Sincronizado. No Samsung Health, confira em Configurações → Conexão Saúde se a leitura está ligada."
                else -> "Sem permissão, nada foi enviado nem lido."
            }
        }
    }

    private fun fuso(quando: Instant) = ZoneId.systemDefault().rules.getOffset(quando)

    private suspend fun enviar(context: Context, cliente: HealthConnectClient, dadas: Set<String>) {
        if (HealthPermission.getWritePermission(ExerciseSessionRecord::class) !in dadas) return
        val d = Repositorio.dados
        val desde = agora() - 30 * 86_400_000L
        fun minha(id: String) = !id.startsWith("saude-") && !id.startsWith("hevy-")

        fun atividade(id: String, versao: Long, de: Long, ate: Long, tipo: Int, titulo: String): ExerciseSessionRecord {
            val inicio = Instant.ofEpochMilli(de)
            val fim = Instant.ofEpochMilli(maxOf(ate, de + 60_000))
            return ExerciseSessionRecord(
                startTime = inicio, startZoneOffset = fuso(inicio), endTime = fim, endZoneOffset = fuso(fim),
                exerciseType = tipo, title = titulo, metadata = Metadata(clientRecordId = id, clientRecordVersion = versao),
            )
        }

        val registros = mutableListOf<androidx.health.connect.client.records.Record>()
        d.sessoes.filter { !it.apagada && it.fim != null && it.inicio >= desde && minha(it.id) }.forEach {
            registros += atividade(it.id, it.atualizadoEm, it.inicio, it.fim!!, ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING, d.tituloDe(it.letra))
        }
        d.cardios.filter { !it.apagado && it.data >= desde && minha(it.id) }.forEach { c ->
            val de = c.data - maxOf(c.duracaoSegundos, 60) * 1000L
            val tipo = when (c.tipo) {
                Atividades.CAMINHADA -> ExerciseSessionRecord.EXERCISE_TYPE_WALKING
                Atividades.BICICLETA -> ExerciseSessionRecord.EXERCISE_TYPE_BIKING
                Atividades.ESTEIRA -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL
                Atividades.ELIPTICO -> ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL
                Atividades.ESCADA -> ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING
                Atividades.REMO -> ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE
                else -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
            }
            registros += atividade(c.id, c.atualizadoEm, de, c.data, tipo, Atividades.rotulo(c.tipo))
            val inicio = Instant.ofEpochMilli(de)
            val fim = Instant.ofEpochMilli(c.data)
            val km = c.km
            if (km != null && HealthPermission.getWritePermission(DistanceRecord::class) in dadas) registros += DistanceRecord(
                startTime = inicio, startZoneOffset = fuso(inicio), endTime = fim, endZoneOffset = fuso(fim),
                distance = Length.meters(km * 1000), metadata = Metadata(clientRecordId = "${c.id}-km", clientRecordVersion = c.atualizadoEm),
            )
            val kcal = c.kcal
            if (kcal != null && kcal > 0 && HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class) in dadas) {
                registros += TotalCaloriesBurnedRecord(
                    startTime = inicio, startZoneOffset = fuso(inicio), endTime = fim, endZoneOffset = fuso(fim),
                    energy = Energy.kilocalories(kcal.toDouble()),
                    metadata = Metadata(clientRecordId = "${c.id}-kcal", clientRecordVersion = c.atualizadoEm),
                )
            }
        }
        if (registros.isNotEmpty()) cliente.insertRecords(registros)

        // O que foi apagado aqui sai de lá também.
        val apagados = d.sessoes.filter { it.apagada && it.inicio >= desde }.map { it.id } +
            d.cardios.filter { it.apagado && it.data >= desde }.map { it.id }
        val meus = apagados.filter(::minha)
        if (meus.isNotEmpty()) cliente.deleteRecords(ExerciseSessionRecord::class, emptyList(), meus)
    }

    private suspend fun trazer(context: Context, cliente: HealthConnectClient, dadas: Set<String>) {
        val desde = TimeRangeFilter.after(Instant.now().minus(Duration.ofDays(30)))
        val cardios = mutableListOf<Cardio>()
        if (HealthPermission.getReadPermission(ExerciseSessionRecord::class) in dadas) {
            cliente.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, desde)).records
                .filter { it.metadata.dataOrigin.packageName != context.packageName }
                .forEach { e ->
                    // Musculação de fora não entra: viria sem séries e sem carga.
                    val tipo = when (e.exerciseType) {
                        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> Atividades.CORRIDA
                        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> Atividades.CAMINHADA
                        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> Atividades.BICICLETA
                        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> Atividades.ESTEIRA
                        ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL -> Atividades.ELIPTICO
                        ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING -> Atividades.ESCADA
                        ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE -> Atividades.REMO
                        else -> return@forEach
                    }
                    val segundos = Duration.between(e.startTime, e.endTime).seconds.toInt()
                    if (segundos < 300) return@forEach
                    val metros = runCatching {
                        cliente.aggregate(
                            AggregateRequest(
                                setOf(DistanceRecord.DISTANCE_TOTAL), TimeRangeFilter.between(e.startTime, e.endTime),
                                setOf(e.metadata.dataOrigin),
                            ),
                        )[DistanceRecord.DISTANCE_TOTAL]?.inMeters
                    }.getOrNull()
                    cardios += Cardio(
                        "saude-${e.metadata.id}", tipo, (segundos + 30) / 60, metros?.let { Math.round(it / 10) / 100.0 },
                        e.endTime.toEpochMilli(), segundos = segundos,
                    )
                }
        }
        val pesos = if (HealthPermission.getReadPermission(WeightRecord::class) !in dadas) emptyList()
        else cliente.readRecords(ReadRecordsRequest(WeightRecord::class, desde)).records
            .filter { it.metadata.dataOrigin.packageName != context.packageName }
            .map { Peso("saude-${it.metadata.id}", Math.round(it.weight.inKilograms * 10) / 10.0, it.time.toEpochMilli()) }
        Acoes.importar(Panorama.deFora(Repositorio.dados, cardios), pesos)
    }

    private suspend fun doDia(cliente: HealthConnectClient, dadas: Set<String>) {
        val zona = ZoneId.systemDefault()
        val meiaNoite = LocalDate.now().atStartOfDay(zona).toInstant()
        val agora = Instant.now()
        if (HealthPermission.getReadPermission(StepsRecord::class) in dadas) {
            passos = cliente.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(meiaNoite, agora)))[StepsRecord.COUNT_TOTAL]
        }
        if (HealthPermission.getReadPermission(SleepSessionRecord::class) in dadas) {
            // A noite passada: o que terminou desde as 18h de ontem.
            val noite = TimeRangeFilter.between(meiaNoite.minus(Duration.ofHours(6)), agora)
            sonoMinutos = cliente.aggregate(AggregateRequest(setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL), noite))[SleepSessionRecord.SLEEP_DURATION_TOTAL]
                ?.toMinutes()
        }
    }
}
