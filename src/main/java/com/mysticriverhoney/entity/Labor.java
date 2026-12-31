package com.mysticriverhoney.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/*
 * Representa um registro de horas trabalhadas
 * no Mystic River Honey.
 *
 * Labor nao representa despesa financeira.
 *
 * Objetivo:
 * - Registrar atividades realizadas.
 * - Registrar horas trabalhadas.
 * - Associar o trabalho a uma temporada.
 * - Permitir calcular Profit per Hour.
 *
 * Nenhum valor financeiro e armazenado aqui.
 */
@Entity
@Table(name = "`Labor`")

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class Labor {

    /*
     * Identificador automatico.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * Temporada associada ao registro.
     */
    @Column(name = "season_id", nullable = false)
    private Long seasonId;

    /*
     * Data da atividade.
     */
    @Column(nullable = false)
    private LocalDate date;

    /*
     * Tipo de atividade realizada.
     *
     * Exemplos:
     * - Bee Installation
     * - Hive Maintenance
     * - Honey Extraction
     * - Bottling
     * - Other
     */
    @Column(nullable = false, length = 100)
    private String activity;

    /*
     * Total de horas trabalhadas.
     *
     * Exemplo:
     * 2.50 = duas horas e meia.
     */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal hours;

    /*
     * Observacoes opcionais.
     */
    @Column(columnDefinition = "TEXT")
    private String notes;
}