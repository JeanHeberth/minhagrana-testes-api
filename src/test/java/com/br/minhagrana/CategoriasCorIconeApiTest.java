package com.br.minhagrana;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.br.minhagrana.CategoriasFixture.corpoCategoria;
import static com.br.minhagrana.ContasFixture.json;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("MG-137 / MG-135 QA-API Cor e ícone das categorias padrão")
class CategoriasCorIconeApiTest extends ApiTestSupport {
    private static final String CARD = "mg137";
    private static final String ROTA = "/api/v1/categorias";
    /** Decisão D1 do PO no MG-135: nome | ícone | cor. */
    private static final List<String[]> DESPESAS = List.of(
            new String[] {"Alimentação", "restaurant", "#E65100"},
            new String[] {"Mercado", "shopping_cart", "#D98A00"},
            new String[] {"Moradia", "home", "#6D4C41"},
            new String[] {"Transporte", "directions_car", "#1565C0"},
            new String[] {"Saúde", "health_and_safety", "#00838F"},
            new String[] {"Educação", "school", "#5E35B1"},
            new String[] {"Lazer", "sports_esports", "#AD1457"},
            new String[] {"Compras", "shopping_bag", "#37474F"},
            new String[] {"Assinaturas", "subscriptions", "#3949AB"},
            new String[] {"Contas e serviços", "receipt_long", "#0277BD"},
            new String[] {"Impostos e taxas", "account_balance", "#827717"},
            new String[] {"Outros", "more_horiz", "#757575"});
    private static final List<String[]> RECEITAS = List.of(
            new String[] {"Salário", "payments", "#00695C"},
            new String[] {"Freelance", "work", "#0097A7"},
            new String[] {"Investimentos", "trending_up", "#33691E"},
            new String[] {"Presente", "redeem", "#C2185B"},
            new String[] {"Reembolso", "assignment_return", "#6A1B9A"},
            new String[] {"Outros", "more_horiz", "#757575"});

    @Test
    @DisplayName("TS-001 despesas padrão retornam icone e cor preenchidos (CA1)")
    void despesasComIconeECor() throws Exception {
        try (var qa = ContaQa.criar(pages, CARD)) {
            assertPreenchidas(listar(qa.access()), "DESPESA", DESPESAS.size());
        }
    }

    @Test
    @DisplayName("TS-002 receitas padrão retornam icone e cor preenchidos (CA2)")
    void receitasComIconeECor() throws Exception {
        try (var qa = ContaQa.criar(pages, CARD)) {
            assertPreenchidas(listar(qa.access()), "RECEITA", RECEITAS.size());
        }
    }

    @Test
    @DisplayName("TS-003 alterar o icone de categoria padrão responde 403 (CA3, RN08)")
    void alterarIconePadrao() throws Exception {
        try (var qa = ContaQa.criar(pages, CARD)) {
            String token = qa.access();
            var padrao = buscar(listar(token), "Mercado", "DESPESA");
            var corpo = corpoCategoria("Mercado", "DESPESA");
            corpo.put("icone", "pets");
            assertProibido(token, padrao, corpo);
        }
    }

    @Test
    @DisplayName("TS-004 alterar a cor de categoria padrão responde 403 (CA3, RN08)")
    void alterarCorPadrao() throws Exception {
        try (var qa = ContaQa.criar(pages, CARD)) {
            String token = qa.access();
            var padrao = buscar(listar(token), "Mercado", "DESPESA");
            var corpo = corpoCategoria("Mercado", "DESPESA");
            corpo.put("cor", "#000000");
            assertProibido(token, padrao, corpo);
        }
    }

    @Test
    @DisplayName("TS-005 icone e cor das 18 categorias padrão iguais à tabela D1 (CA4)")
    void valoresDaTabelaD1() throws Exception {
        try (var qa = ContaQa.criar(pages, CARD)) {
            var categorias = listar(qa.access());
            assertTabela(categorias, "DESPESA", DESPESAS);
            assertTabela(categorias, "RECEITA", RECEITAS);
        }
    }

    @Test
    @DisplayName("TS-006 cor fora de #RRGGBB no POST responde 400 no campo cor (CA5)")
    void corInvalida() throws Exception {
        try (var qa = ContaQa.criar(pages, CARD)) {
            String token = qa.access();
            int total = listar(token).size();
            for (String cor : new String[] {"verde", "#FFF", "#GGGGGG", ""}) {
                var corpo = corpoCategoria("Cor inválida", "DESPESA");
                corpo.put("cor", cor);
                var resposta = expect(400, pages.categorias.criar(token, json(corpo)));
                assertProblem(resposta, 400, "dados-inválidos", "Dados inválidos", ROTA);
                List<String> campos = resposta.json().path("erros").findValuesAsText("campo");
                assertTrue(campos.contains("cor"), () -> "cor \"" + cor + "\" ausente em erros " + campos);
            }
            assertEquals(total, listar(token).size(), "nada foi criado");
        }
    }

    @Test
    @DisplayName("TS-007 POST sem cor e sem icone responde 201 com #9E9E9E e category (CA6) e PUT ausente mantém")
    void padroesDaPersonalizada() throws Exception {
        try (var qa = ContaQa.criar(pages, CARD)) {
            String token = qa.access();
            var criada = expect(201, pages.categorias.criar(token, json(corpoCategoria("Padrões D3", "DESPESA")))).json();
            assertEquals("#9E9E9E", criada.path("cor").asText());
            assertEquals("category", criada.path("icone").asText());

            var comValores = corpoCategoria("Padrões D3", "DESPESA");
            comValores.put("icone", "pets");
            comValores.put("cor", "#aBc123");
            String id = criada.path("id").asText();
            var editada = expect(200, pages.categorias.editar(token, id, json(comValores))).json();
            assertEquals("#aBc123", editada.path("cor").asText(), "cor devolvida como enviada");
            assertEquals("pets", editada.path("icone").asText());

            var semCampos = expect(200, pages.categorias.editar(token, id,
                    json(corpoCategoria("Padrões D3", "DESPESA")))).json();
            assertEquals("#aBc123", semCampos.path("cor").asText(), "PUT sem cor mantém");
            assertEquals("pets", semCampos.path("icone").asText(), "PUT sem icone mantém");
        }
    }

    private void assertProibido(String token, JsonNode padrao, Map<String, Object> corpo) throws Exception {
        String id = padrao.path("id").asText();
        var resposta = expect(403, pages.categorias.editar(token, id, json(corpo)));
        assertProblem(resposta, 403, "operação-não-permitida", "Operação não permitida", ROTA + "/" + id);
        assertEquals(padrao, buscar(listar(token), padrao.path("nome").asText(), "DESPESA"), "padrão inalterada");
    }

    private static void assertPreenchidas(JsonNode categorias, String tipo, int esperadas) {
        int contadas = 0;
        for (JsonNode categoria : categorias) {
            if (tipo.equals(categoria.path("tipo").asText())) {
                contadas++;
                assertFalse(categoria.path("icone").asText().isBlank(), () -> "icone vazio: " + categoria);
                assertFalse(categoria.path("cor").asText().isBlank(), () -> "cor vazia: " + categoria);
            }
        }
        assertEquals(esperadas, contadas, "categorias padrão de " + tipo);
    }

    private static void assertTabela(JsonNode categorias, String tipo, List<String[]> tabela) {
        for (String[] linha : tabela) {
            var categoria = buscar(categorias, linha[0], tipo);
            assertEquals(linha[1], categoria.path("icone").asText(), () -> "icone de " + tipo + " " + linha[0]);
            assertEquals(linha[2], categoria.path("cor").asText(), () -> "cor de " + tipo + " " + linha[0]);
        }
    }

    private JsonNode listar(String token) throws Exception {
        return expect(200, pages.categorias.listar(token)).json();
    }

    private static JsonNode buscar(JsonNode categorias, String nome, String tipo) {
        for (JsonNode categoria : categorias) {
            if (nome.equals(categoria.path("nome").asText()) && tipo.equals(categoria.path("tipo").asText())) {
                return categoria;
            }
        }
        throw new AssertionError("Categoria ausente: " + tipo + " " + nome);
    }
}
