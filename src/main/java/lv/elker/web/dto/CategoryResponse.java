package lv.elker.web.dto;


import jakarta.validation.Valid;
import lombok.Getter;

@Getter
public class CategoryResponse {


    private final Long id;
    private final String name;
    private final String description;

    public CategoryResponse(Long id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }
}
