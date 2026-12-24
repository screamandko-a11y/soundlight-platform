package lv.elker.web.service;


import lv.elker.web.dto.CategoryResponse;
import lv.elker.web.dto.EquipmentResponse;
import lv.elker.web.repository.equipment.Category;
import lv.elker.web.repository.equipment.Equipment;
import lv.elker.web.repository.equipment.EquipmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;

    public EquipmentService(EquipmentRepository equipmentRepository) {
        this.equipmentRepository = equipmentRepository;
    }


    @Transactional(readOnly = true)
    public Optional<EquipmentResponse> findEquipmentById(Long id) {
        return equipmentRepository.findByIdAndActiveTrue(id)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<EquipmentResponse> listEquipment() {
        return equipmentRepository.findAllByActiveTrueOrderByIdAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private EquipmentResponse toResponse(Equipment equipment) {
        Category category = equipment.getCategory();
        CategoryResponse categoryResponse = new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription()
        );

        return new EquipmentResponse(
                equipment.getId(),
                equipment.getSku(),
                equipment.getName(),
                equipment.getDescription(),
                equipment.getDailyRate(),
                equipment.getCurrency(),
                categoryResponse
        );
    }
}