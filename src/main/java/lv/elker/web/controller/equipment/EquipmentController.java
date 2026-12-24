package lv.elker.web.controller.equipment;

import lv.elker.web.dto.EquipmentResponse;
import lv.elker.web.service.EquipmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;


import java.util.List;

@RestController
@RequestMapping("/api/equipment")
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping
    public List<EquipmentResponse> listEquipment(@RequestParam(name = "categoryId", required = false) Long categoryId
    ) {
        return equipmentService.listEquipment(categoryId);
    }


//    @GetMapping
//    public List<EquipmentResponse> listEquipment() {
//        return equipmentService.listEquipment();
//    }

    @GetMapping("/{id}")
    public ResponseEntity<EquipmentResponse> getEquipment(@PathVariable("id") Long id) {
        return ResponseEntity.of(equipmentService.findEquipmentById(id));
    }

}