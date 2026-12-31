package com.mysticriverhoney.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/*
 * Recebe os dados enviados pelo formulario New Sale.
 *
 * Esta classe nao representa uma tabela do MySQL.
 * Ela transporta os dados para o SalesService.
 */
public class SaleRequest {

    private Long customerId;

    private LocalDate saleDate;

    private Integer returnedJars;

    private BigDecimal discountPerJar;

    private BigDecimal specialDiscount;

    private String notes;

    private List<SaleItemRequest> items;

    public SaleRequest() {
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(LocalDate saleDate) {
        this.saleDate = saleDate;
    }

    public Integer getReturnedJars() {
        return returnedJars;
    }

    public void setReturnedJars(Integer returnedJars) {
        this.returnedJars = returnedJars;
    }

    public BigDecimal getDiscountPerJar() {
        return discountPerJar;
    }

    public void setDiscountPerJar(BigDecimal discountPerJar) {
        this.discountPerJar = discountPerJar;
    }

    public BigDecimal getSpecialDiscount() {
        return specialDiscount;
    }

    public void setSpecialDiscount(BigDecimal specialDiscount) {
        this.specialDiscount = specialDiscount;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public List<SaleItemRequest> getItems() {
        return items;
    }

    public void setItems(List<SaleItemRequest> items) {
        this.items = items;
    }
}