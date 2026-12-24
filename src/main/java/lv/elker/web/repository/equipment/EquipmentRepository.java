package lv.elker.web.repository.equipment;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {


    @EntityGraph(attributePaths = "category")
    List<Equipment> findAllByActiveTrueOrderByIdAsc();


    @EntityGraph(attributePaths = "category")
    Optional<Equipment> findByIdAndActiveTrue(Long id);

    @EntityGraph(attributePaths = "category")
    List<Equipment> findAllByActiveTrueAndCategory_IdOrderByIdAsc(Long categoryId);
}
