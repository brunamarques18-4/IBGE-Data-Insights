package br.com.ibgedatainsights.service

import br.com.ibgedatainsights.model.Localidade
import br.com.ibgedatainsights.model.NomeFrequencia
import br.com.ibgedatainsights.model.Rankings
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Comunicação HTTP e mapeamento das respostas públicas do IBGE. */
class IbgeService {
    private val base = "https://servicodados.ibge.gov.br/api"
    private val localidadesCache = mutableMapOf<Boolean, List<Localidade>>()
    private val rankingsCache = mutableMapOf<Int, Rankings>()

    fun localidades(municipios: Boolean): List<Localidade> {
        localidadesCache[municipios]?.let { return it }
        val json = JSONArray(get("$base/v1/localidades/${if (municipios) "municipios" else "estados"}"))
        val lista = (0 until json.length()).map { i ->
            val item = json.getJSONObject(i)
            val uf = if (municipios) item.optJSONObject("microrregiao")
                ?.optJSONObject("mesorregiao")?.optJSONObject("UF")?.optString("sigla").orEmpty()
                else item.optString("sigla")
            Localidade(item.getInt("id"), item.getString("nome"), uf)
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.nome })
        localidadesCache[municipios] = lista
        return lista
    }

    fun rankings(id: Int): Rankings {
        rankingsCache[id]?.let { return it }
        val raiz = "$base/v3/nomes/2022/localidade/$id/ranking"
        val resultado = Rankings(
            ranking("$raiz/nome?sexo=M"),
            ranking("$raiz/nome?sexo=F"),
            ranking("$raiz/sobrenome")
        )
        rankingsCache[id] = resultado
        return resultado
    }

    private fun ranking(url: String): List<NomeFrequencia> {
        val texto = get(url).trim()
        val array = if (texto.startsWith("[")) JSONArray(texto) else {
            val obj = JSONObject(texto)
            obj.optJSONArray("items") ?: obj.optJSONArray("ranking") ?: obj.optJSONArray("data")
                ?: throw IllegalStateException("Formato de ranking inesperado")
        }
        return (0 until minOf(array.length(), 10)).map { i ->
            val item = array.getJSONObject(i)
            val nome = item.optString("nome").ifBlank { item.optString("sobrenome") }
            if (nome.isBlank() || !item.has("frequencia")) throw IllegalStateException("Item de ranking incompleto")
            NomeFrequencia(nome, item.optInt("rank", i + 1), item.getLong("frequencia"))
        }
    }

    private fun get(url: String): String {
        val conexao = URL(url).openConnection() as HttpURLConnection
        try {
            conexao.connectTimeout = 15000
            conexao.readTimeout = 30000
            conexao.setRequestProperty("Accept", "application/json")
            val status = conexao.responseCode
            if (status !in 200..299) throw IllegalStateException("IBGE retornou HTTP $status")
            return conexao.inputStream.bufferedReader().use { it.readText() }
        } finally { conexao.disconnect() }
    }
}
