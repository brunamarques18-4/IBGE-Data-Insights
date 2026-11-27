package br.com.ibgedatainsights.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*
import br.com.ibgedatainsights.model.Localidade
import br.com.ibgedatainsights.model.NomeFrequencia
import br.com.ibgedatainsights.service.IbgeService
import java.text.NumberFormat
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val principal = Handler(Looper.getMainLooper())
    private val service = IbgeService()
    private var geracao = 0
    private lateinit var tipo: Spinner
    private lateinit var localidade: Spinner
    private lateinit var pesquisa: EditText
    private lateinit var sugestoes: LinearLayout
    private lateinit var rotuloLocalidade: TextView
    private lateinit var status: TextView
    private lateinit var resultado: LinearLayout
    private lateinit var progresso: ProgressBar
    private lateinit var tentar: Button
    private var opcoes: List<Localidade> = emptyList()
    private var opcoesFiltradas: List<Localidade> = emptyList()
    private var indicePesquisa: List<Pair<Localidade, String>> = emptyList()
    private var filtroPendente: Runnable? = null
    private var preenchendoPesquisa = false
    private var acaoTentar: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(10, 36, 55)
        window.navigationBarColor = Color.rgb(10, 36, 55)
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val corpo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(20), dp(20), dp(28)); setBackgroundColor(Color.rgb(242, 247, 247)) }
        scroll.addView(corpo)
        val cabecalho = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.rgb(10, 44, 62), Color.rgb(13, 102, 102))).apply { cornerRadius = dp(22).toFloat() }
        }
        cabecalho.addView(texto("IBGE  /  DATA INSIGHTS", 11f, true, Color.rgb(142, 231, 209)))
        cabecalho.addView(texto("Nomes que contam histórias.", 27f, true, Color.WHITE).apply { setPadding(0, dp(12), 0, dp(8)) })
        cabecalho.addView(texto("Explore os nomes mais frequentes em cada canto do Brasil.", 15f, false, Color.rgb(217, 237, 235)))
        cabecalho.addView(texto("CENSO DEMOGRÁFICO 2022", 11f, true, Color.rgb(142, 231, 209)).apply { setPadding(0, dp(18), 0, 0) })
        corpo.addView(cabecalho)

        val filtros = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = fundo(Color.WHITE, 18)
        }
        corpo.addView(filtros, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })
        filtros.addView(texto("Explore por localidade", 19f, true))
        filtros.addView(texto("Escolha onde você quer consultar", 13f, false, Color.rgb(100, 116, 126)).apply { setPadding(0, dp(4), 0, dp(12)) })
        filtros.addView(texto("TIPO DE LOCALIDADE", 11f, true, Color.rgb(72, 98, 103)).apply { setPadding(0, dp(8), 0, dp(5)) })
        tipo = Spinner(this)
        tipo.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Estado", "Município"))
        tipo.background = fundo(Color.rgb(241, 247, 246), 10)
        tipo.setPadding(dp(12), 0, dp(12), 0)
        filtros.addView(tipo, LinearLayout.LayoutParams(-1, dp(52)))
        pesquisa = EditText(this).apply {
            hint = "Pesquisar município (ex.: São Paulo)"
            textSize = 15f
            setSingleLine(true)
            setPadding(dp(12), 0, dp(12), 0)
            background = fundo(Color.rgb(241, 247, 246), 10)
            visibility = View.GONE
            contentDescription = "Pesquisar município pelo nome ou estado"
        }
        filtros.addView(pesquisa, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(16) })
        sugestoes = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        filtros.addView(sugestoes)
        rotuloLocalidade = texto("LOCALIDADE", 11f, true, Color.rgb(72, 98, 103)).apply { setPadding(0, dp(16), 0, dp(5)) }
        filtros.addView(rotuloLocalidade)
        localidade = Spinner(this)
        localidade.background = fundo(Color.rgb(241, 247, 246), 10)
        localidade.setPadding(dp(12), 0, dp(12), 0)
        filtros.addView(localidade, LinearLayout.LayoutParams(-1, dp(52)))
        progresso = ProgressBar(this).apply { visibility = View.GONE; indeterminateTintList = android.content.res.ColorStateList.valueOf(Color.rgb(15, 118, 110)) }
        filtros.addView(progresso, LinearLayout.LayoutParams(dp(32), dp(32)).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(14) })
        status = texto("Carregando...", 13f, false, Color.rgb(78, 100, 106)).apply { setPadding(0, dp(14), 0, 0) }
        filtros.addView(status)
        tentar = Button(this).apply { text = "Tentar novamente"; isAllCaps = false; visibility = View.GONE; setOnClickListener { acaoTentar?.invoke() } }
        filtros.addView(tentar)
        resultado = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        corpo.addView(resultado)
        corpo.addView(texto("FONTE: IBGE  •  CENSO 2022", 10f, true, Color.rgb(108, 129, 131)).apply { gravity = Gravity.CENTER; setPadding(0, dp(28), 0, dp(8)) })
        setContentView(scroll)
        tipo.onItemSelectedListener = listener { carregar(it == 1) }
        localidade.onItemSelectedListener = listener { pos -> if (tipo.selectedItemPosition == 0 && pos > 0 && pos <= opcoesFiltradas.size) consultar(opcoesFiltradas[pos - 1]) }
        pesquisa.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (preenchendoPesquisa || tipo.selectedItemPosition != 1 || opcoes.isEmpty()) return
                geracao++
                resultado.removeAllViews()
                filtroPendente?.let { principal.removeCallbacks(it) }
                sugestoes.visibility = View.GONE
                ocupado(false, "Pesquisando municípios...")
                val termo = s?.toString().orEmpty()
                val tarefa = Runnable {
                    filtrarLocalidades(termo)
                    ocupado(false, when {
                        termo.isBlank() -> "Digite o nome ou a sigla do estado."
                        opcoesFiltradas.isEmpty() -> "Nenhum município encontrado."
                        else -> "Selecione um município abaixo da pesquisa."
                    })
                    filtroPendente = null
                }
                filtroPendente = tarefa
                principal.postDelayed(tarefa, 250)
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun carregar(municipios: Boolean) {
        val atual = ++geracao
        filtroPendente?.let { principal.removeCallbacks(it) }
        filtroPendente = null
        opcoes = emptyList()
        opcoesFiltradas = emptyList()
        indicePesquisa = emptyList()
        pesquisa.setText("")
        pesquisa.visibility = if (municipios) View.VISIBLE else View.GONE
        sugestoes.removeAllViews()
        sugestoes.visibility = View.GONE
        localidade.visibility = if (municipios) View.GONE else View.VISIBLE
        rotuloLocalidade.visibility = if (municipios) View.GONE else View.VISIBLE
        localidade.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Carregando..."))
        resultado.removeAllViews()
        ocupado(true, "Buscando localidades...")
        executor.execute {
            val resposta = runCatching {
                val lista = service.localidades(municipios)
                lista to if (municipios) lista.map { it to normalizar(it.toString()) } else emptyList()
            }
            principal.post {
                if (atual != geracao || isFinishing || isDestroyed) return@post
                resposta.onSuccess { (lista, indice) ->
                    opcoes = lista
                    indicePesquisa = indice
                    filtrarLocalidades(pesquisa.text.toString())
                    ocupado(false, if (municipios) "Digite o nome ou a sigla do estado." else "Selecione uma localidade.")
                }.onFailure {
                    ocupado(false, "Não foi possível carregar as localidades. Verifique sua conexão.")
                    acaoTentar = { carregar(municipios) }
                    tentar.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun filtrarLocalidades(termo: String) {
        val busca = normalizar(termo)
        opcoesFiltradas = if (busca.isEmpty()) opcoes else indicePesquisa.filter { it.second.contains(busca) }.map { it.first }
        if (tipo.selectedItemPosition == 1) {
            sugestoes.removeAllViews()
            sugestoes.visibility = if (busca.isNotEmpty() && opcoesFiltradas.isNotEmpty()) View.VISIBLE else View.GONE
            if (busca.isNotEmpty()) {
                opcoesFiltradas.take(8).forEach { item ->
                    val opcao = texto(item.toString(), 15f).apply {
                        setPadding(dp(12), dp(14), dp(12), dp(14))
                        isClickable = true
                        isFocusable = true
                        contentDescription = "Selecionar $item"
                        setOnClickListener {
                            preenchendoPesquisa = true
                            pesquisa.setText(item.toString())
                            pesquisa.setSelection(pesquisa.text.length)
                            preenchendoPesquisa = false
                            sugestoes.visibility = View.GONE
                            pesquisa.clearFocus()
                            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(pesquisa.windowToken, 0)
                            consultar(item)
                        }
                    }
                    sugestoes.addView(opcao, LinearLayout.LayoutParams(-1, -2))
                }
                if (opcoesFiltradas.size > 8) {
                    sugestoes.addView(texto("Mais resultados disponíveis. Digite mais letras para refinar.", 12f, false, Color.rgb(100, 116, 126)).apply { setPadding(dp(12), dp(8), dp(12), dp(8)) })
                }
            }
            return
        }
        val titulo = if (opcoesFiltradas.isEmpty()) "Nenhuma localidade encontrada" else "Selecione uma localidade"
        localidade.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf(titulo) + opcoesFiltradas.map { it.toString() })
    }

    private fun normalizar(valor: String): String = Normalizer.normalize(valor, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "").lowercase(Locale("pt", "BR")).trim()

    private fun consultar(item: Localidade) {
        val atual = ++geracao
        resultado.removeAllViews()
        ocupado(true, "Consultando ${item}...")
        executor.execute {
            val resposta = runCatching { service.rankings(item.id) }
            principal.post {
                if (atual != geracao || isFinishing || isDestroyed) return@post
                resposta.onSuccess {
                    ocupado(false, "Ranking: $item")
                    secao("Homens", it.homens)
                    secao("Mulheres", it.mulheres)
                    secao("Sobrenomes", it.sobrenomes)
                }.onFailure {
                    ocupado(false, "Não foi possível consultar os nomes. Verifique sua conexão e tente novamente.")
                    acaoTentar = { consultar(item) }
                    tentar.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun secao(titulo: String, itens: List<NomeFrequencia>) {
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(18), dp(18), dp(12)); background = fundo(Color.WHITE, 18) }
        resultado.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        val cor = when (titulo) { "Homens" -> Color.rgb(21, 107, 125); "Mulheres" -> Color.rgb(158, 69, 104); else -> Color.rgb(122, 91, 165) }
        card.addView(texto(titulo.uppercase(Locale("pt", "BR")), 12f, true, cor))
        card.addView(texto("Mais frequentes", 19f, true).apply { setPadding(0, dp(5), 0, dp(12)) })
        if (itens.isEmpty()) card.addView(texto("Nenhum dado disponível.", 14f))
        val formato = NumberFormat.getIntegerInstance(Locale("pt", "BR"))
        itens.forEach { item ->
            val linha = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(8)) }
            val posicao = texto("${item.posicao}º", 13f, true, cor).apply { gravity = Gravity.CENTER; background = fundo(Color.rgb(241, 247, 246), 9) }
            linha.addView(posicao, LinearLayout.LayoutParams(dp(42), dp(42)))
            val detalhes = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
            detalhes.addView(texto(item.nome, 16f, true))
            detalhes.addView(texto("${formato.format(item.frequencia)} registros", 12f, false, Color.rgb(100, 116, 126)).apply { setPadding(0, dp(3), 0, 0) })
            linha.addView(detalhes, LinearLayout.LayoutParams(0, -2, 1f))
            card.addView(linha)
        }
    }

    private fun ocupado(ativo: Boolean, mensagem: String) {
        progresso.visibility = if (ativo) View.VISIBLE else View.GONE
        tentar.visibility = View.GONE
        status.text = mensagem
    }

    private fun texto(valor: String, tamanho: Float, negrito: Boolean = false, cor: Int = Color.rgb(15, 36, 46)) = TextView(this).apply {
        text = valor; textSize = tamanho; setTextColor(cor)
        if (negrito) setTypeface(null, Typeface.BOLD)
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density + 0.5f).toInt()
    private fun fundo(cor: Int, raio: Int) = GradientDrawable().apply { setColor(cor); cornerRadius = dp(raio).toFloat() }

    private fun listener(acao: (Int) -> Unit) = object : android.widget.AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) = acao(position)
        override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
    }

    override fun onDestroy() { geracao++; filtroPendente?.let { principal.removeCallbacks(it) }; executor.shutdownNow(); super.onDestroy() }
}
