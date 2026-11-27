package br.com.ibgedatainsights.model

data class Localidade(val id: Int, val nome: String, val uf: String) {
    override fun toString(): String = if (uf.isBlank()) nome else "$nome ($uf)"
}

data class NomeFrequencia(val nome: String, val posicao: Int, val frequencia: Long)
data class Rankings(val homens: List<NomeFrequencia>, val mulheres: List<NomeFrequencia>, val sobrenomes: List<NomeFrequencia>)
