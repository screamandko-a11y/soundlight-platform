package lv.elker.web.controller.equipment;

import lv.elker.web.dto.EquipmentResponse;
import lv.elker.web.service.EquipmentService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/equipment")
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping
    public List<EquipmentResponse> listEquipment(
            @RequestParam(name = "categoryId", required = false) Long categoryId
    ) {
        return equipmentService.listEquipment(categoryId);
    }

    @GetMapping("/{id}")
    public EquipmentResponse getEquipment(@PathVariable("id") Long id) {
        return equipmentService.findEquipmentById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment not found."));
    }

}
