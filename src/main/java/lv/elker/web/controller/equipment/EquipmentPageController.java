package lv.elker.web.controller.equipment;

import lv.elker.web.service.EquipmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class EquipmentPageController {

    private final EquipmentService equipmentService;

    public EquipmentPageController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping("/equipment")
    public String showEquipment(Model model) {
        model.addAttribute("equipmentItems", equipmentService.listEquipment());
        return "equipment";
    }
}
