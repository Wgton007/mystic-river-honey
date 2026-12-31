package com.mysticriverhoney.entity;

import java.math.BigDecimal;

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
 * Representa uma temporada do Mystic River Honey.
 *
 * Cada temporada pode ter seu proprio valor
 * padrao por hora para atividades de Labor.
 *
 * Temporadas antigas podem manter esse
 * valor vazio (null).
 */
@Entity
@Table(name = "Season")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Season {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Ano da temporada.
    private Integer year;

    // Situacao da temporada.
    private String status;

    // Observacoes gerais.
    private String notes;

    /*
     * Valor padrao por hora para Labor.
     *
     * Todas as atividades da mesma temporada
     * utilizam esse valor.
     *
     * Pode ficar vazio em temporadas antigas.
     */
    @Column(name = "labor_hourly_rate",
            precision = 10, scale = 2)
    private BigDecimal laborHourlyRate;
}