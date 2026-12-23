package lv.elker.web.dto;

import lombok.Getter;

import java.math.BigDecimal;


@Getter
public class EquipmentResponse {

    private final Long id;
    private final String sku;
    private final String name;
    private final String description;
    private final BigDecimal dailyRate;
    private final String currency;
    private final CategoryResponse category;

    public EquipmentResponse(
            Long id,
            String sku,
            String name,
            String description,
            BigDecimal dailyRate,
            String currency,
            CategoryResponse category
    ) {
        this.id = id;
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.dailyRate = dailyRate;
        this.currency = currency;
        this.category = category;
    }

}
