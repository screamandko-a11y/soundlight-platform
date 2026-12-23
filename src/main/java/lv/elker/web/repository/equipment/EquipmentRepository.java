package lv.elker.web.repository.equipment;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {


    @EntityGraph(attributePaths = "category")
    List<Equipment> findAllByActiveTrueOrderByIdAsc();
}
