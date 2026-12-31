package com.mysticriverhoney.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/*
 * =====================================================
 * HISTORICAL RECORDS SERVICE
 * =====================================================
 *
 * Responsavel por consultar registros historicos
 * recuperados das fotografias de George.
 *
 * Os dados ficam no arquivo:
 *
 * src/main/resources/historical/historical-records.csv
 *
 * Este Service:
 *
 * - Le o arquivo CSV.
 * - Preserva campos vazios.
 * - Permite consultar registros por periodo.
 * - Nao altera o banco MySQL.
 * - Nao movimenta Products ou Inventory.
 *
 * IMPORTANTE:
 *
 * O periodo 2025/2026 nao representa
 * automaticamente a Season 2025.
 */
@Service
public class HistoricalRecordsService {

    /*
     * Localizacao do arquivo dentro de resources.
     */
    private static final String FILE_PATH =
            "historical/historical-records.csv";

    /*
     * =====================================================
     * LISTAR TODOS OS REGISTROS
     * =====================================================
     *
     * Le o CSV e retorna uma lista.
     *
     * Cada registro e representado por um Map.
     *
     * Exemplo:
     *
     * record_type -> Sale
     * source_period -> 2025/2026
     * customer_or_supplier -> Syrus
     *
     * Nenhum registro e salvo no banco.
     */
    public List<Map<String, String>> listarTodos() {

        List<Map<String, String>> registros =
                new ArrayList<>();

        ClassPathResource resource =
                new ClassPathResource(FILE_PATH);

        /*
         * Se o arquivo nao existir,
         * interrompemos com uma mensagem clara.
         */
        if (!resource.exists()) {

            throw new IllegalStateException(
                    "Historical CSV file not found: " + FILE_PATH
            );
        }

        /*
         * Abre o arquivo utilizando UTF-8.
         */
        try (
                InputStream input = resource.getInputStream();

                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(
                                        input,
                                        StandardCharsets.UTF_8
                                )
                        )
        ) {

            /*
             * Le os registros respeitando:
             *
             * - Campos entre aspas.
             * - Virgulas dentro de textos.
             * - Quebras de linha dentro de campos.
             */
            List<List<String>> linhas = lerCsv(reader);

            if (linhas.isEmpty()) {
                return registros;
            }

            /*
             * A primeira linha contem
             * os nomes das colunas.
             */
            List<String> cabecalho = linhas.get(0);

            /*
             * Remove o marcador UTF-8 BOM,
             * caso exista no primeiro campo.
             */
            if (!cabecalho.isEmpty()) {

                cabecalho.set(
                        0,
                        cabecalho.get(0).replace("\uFEFF", "")
                );
            }

            /*
             * Percorre os registros depois
             * do cabecalho.
             */
            for (int i = 1; i < linhas.size(); i++) {

                List<String> valores = linhas.get(i);

                /*
                 * Ignora linhas completamente vazias.
                 */
                boolean linhaVazia = true;

                for (String valor : valores) {

                    if (!valor.isBlank()) {
                        linhaVazia = false;
                        break;
                    }
                }

                if (linhaVazia) {
                    continue;
                }

                /*
                 * Associa cada valor ao nome
                 * da coluna correspondente.
                 */
                Map<String, String> registro =
                        new LinkedHashMap<>();

                for (int coluna = 0;
                     coluna < cabecalho.size();
                     coluna++) {

                    String nome = cabecalho.get(coluna);

                    String valor = "";

                    if (coluna < valores.size()) {
                        valor = valores.get(coluna);
                    }

                    registro.put(nome, valor);
                }

                registros.add(registro);
            }

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Unable to read historical CSV file.",
                    e
            );
        }

        return registros;
    }

    /*
     * =====================================================
     * LISTAR POR PERIODO ORIGINAL
     * =====================================================
     *
     * Exemplo:
     *
     * listarPorPeriodo("2025/2026")
     *
     * Retorna somente registros cuja coluna
     * source_period corresponde ao periodo.
     *
     * Nao altera a temporada selecionada.
     */
    public List<Map<String, String>> listarPorPeriodo(
            String periodo) {

        List<Map<String, String>> resultado =
                new ArrayList<>();

        if (periodo == null || periodo.isBlank()) {
            return resultado;
        }

        for (Map<String, String> registro : listarTodos()) {

            String periodoRegistro =
                    registro.getOrDefault(
                            "source_period",
                            ""
                    );

            if (periodo.equalsIgnoreCase(
                    periodoRegistro.trim())) {

                resultado.add(registro);
            }
        }

        return resultado;
    }

    /*
     * =====================================================
     * LISTAR POR TEMPORADA CONFIRMADA
     * =====================================================
     *
     * Consulta somente registros que possuem
     * um ano explicitamente confirmado.
     *
     * A coluna utilizada e:
     *
     * season_year_confirmed
     *
     * Se estiver vazia, o registro nao aparece
     * automaticamente em nenhuma Season.
     */
    public List<Map<String, String>> listarPorTemporada(
            Integer ano) {

        List<Map<String, String>> resultado =
                new ArrayList<>();

        if (ano == null) {
            return resultado;
        }

        String anoProcurado = ano.toString();

        for (Map<String, String> registro : listarTodos()) {

            String anoRegistro =
                    registro.getOrDefault(
                            "season_year_confirmed",
                            ""
                    );

            if (anoProcurado.equals(anoRegistro.trim())) {

                resultado.add(registro);
            }
        }

        return resultado;
    }

    /*
     * =====================================================
     * LER CSV
     * =====================================================
     *
     * Este metodo interpreta o formato CSV.
     *
     * Uma virgula separa colunas somente
     * quando nao estamos dentro de aspas.
     *
     * Duas aspas seguidas representam
     * uma aspa dentro do texto.
     *
     * Exemplo:
     *
     * "Marco, Gino's Tailor",12
     *
     * O nome permanece em uma unica coluna.
     */
    private List<List<String>> lerCsv(
            BufferedReader reader) throws IOException {

        List<List<String>> linhas =
                new ArrayList<>();

        List<String> linhaAtual =
                new ArrayList<>();

        StringBuilder campoAtual =
                new StringBuilder();

        boolean dentroDeAspas = false;

        int caractere;

        /*
         * Le o arquivo caractere por caractere.
         */
        while ((caractere = reader.read()) != -1) {

            char atual = (char) caractere;

            /*
             * Trata aspas.
             */
            if (atual == '"') {

                if (dentroDeAspas) {

                    reader.mark(1);

                    int proximo = reader.read();

                    if (proximo == '"') {

                        campoAtual.append('"');

                    } else {

                        dentroDeAspas = false;

                        if (proximo != -1) {
                            reader.reset();
                        }
                    }

                } else {

                    dentroDeAspas = true;
                }

                continue;
            }

            /*
             * Virgula fora de aspas:
             * termina o campo.
             */
            if (atual == ',' && !dentroDeAspas) {

                linhaAtual.add(campoAtual.toString());

                campoAtual.setLength(0);

                continue;
            }

            /*
             * Quebra de linha fora de aspas:
             * termina o registro.
             */
            if ((atual == '\n' || atual == '\r')
                    && !dentroDeAspas) {

                /*
                 * Ignora o segundo caractere
                 * de uma quebra CRLF.
                 */
                if (atual == '\r') {

                    reader.mark(1);

                    int proximo = reader.read();

                    if (proximo != '\n' && proximo != -1) {
                        reader.reset();
                    }
                }

                linhaAtual.add(campoAtual.toString());

                linhas.add(linhaAtual);

                linhaAtual = new ArrayList<>();

                campoAtual.setLength(0);

                continue;
            }

            /*
             * Caractere normal.
             */
            campoAtual.append(atual);
        }

        /*
         * Impede aceitar um arquivo com
         * aspas abertas incorretamente.
         */
        if (dentroDeAspas) {

            throw new IOException(
                    "Invalid CSV: unclosed quoted field."
            );
        }

        /*
         * Adiciona a ultima linha,
         * caso o arquivo nao termine com Enter.
         */
        if (!linhaAtual.isEmpty()
                || campoAtual.length() > 0) {

            linhaAtual.add(campoAtual.toString());

            linhas.add(linhaAtual);
        }

        return linhas;
    }
}