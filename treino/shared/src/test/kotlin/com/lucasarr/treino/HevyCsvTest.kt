package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals

class HevyCsvTest {
    @Test fun `leva os treinos feitos no app e deixa de fora o que veio do Hevy`() {
        val d = Dados(
            sessoes = listOf(
                Sessao("s1", "B", 0, fim = 45 * 60_000L),
                Sessao("hevy-x", "A", 0, fim = 60_000),
                Sessao("aberta", "C", 0),
            ),
            series = listOf(
                Serie("s1", "leg-press", 1, "Leg press", 22.5, 12, 10),
                Serie("s1", "prancha", 1, "Prancha", 0.0, 40, 20),
                Serie("hevy-x", "leg-press", 1, "Leg press", 10.0, 10, 1),
            ),
        )
        val linhas = HevyCsv.gerar(d) { "2026-12-31 07:30:00" }.trim().lines()
        assertEquals(3, linhas.size)
        assertEquals("2026-12-31 07:30:00,\"${d.tituloDe("B")}\",45m,\"Leg Press (Machine)\",1,22.5,12,0,0,,,", linhas[1])
        assertEquals("2026-12-31 07:30:00,\"${d.tituloDe("B")}\",45m,\"Plank\",1,0,0,0,40,,,", linhas[2])
    }

    @Test fun `sem treino feito não gera arquivo`() {
        assertEquals("", HevyCsv.gerar(Dados()) { "" })
    }
}
