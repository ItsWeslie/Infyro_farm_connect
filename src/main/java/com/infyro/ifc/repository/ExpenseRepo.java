package com.infyro.ifc.repository;

import com.infyro.ifc.model.Expense;
import com.infyro.ifc.repository.projectionInterface.CategoryTotal;
import com.infyro.ifc.repository.projectionInterface.ExpenseBreakDownProjection;
import com.infyro.ifc.repository.projectionInterface.ExpenseSummaryProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepo extends JpaRepository<Expense, Long> {

    @Query("""
        SELECT e
        FROM Expense e
        WHERE e.farm.id = :farmId
          AND e.farm.owner.email = :email
        ORDER BY e.expenseDate DESC, e.createdAt DESC
    """)
    List<Expense> findByFarm(@Param("farmId") Long farmId,
                             @Param("email") String email);

    @Query("""
        SELECT e.category AS category, SUM(e.amount) AS total, COUNT(e) AS recordCount
        FROM Expense e
        WHERE e.farm.id = :farmId
          AND e.farm.owner.email = :email
          AND e.voided = false
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
        GROUP BY e.category
    """)
    List<CategoryTotal> summarizeByFarm(@Param("farmId") Long farmId,
                                        @Param("email") String email,
                                        @Param("startDate") LocalDate startDate,
                                        @Param("endDate") LocalDate endDate);

    Optional<Expense> findByIdAndFarm_Owner_Email(Long id, String email);

    boolean existsByFarm_Id(Long farmId);
    boolean existsByCropPlanting_Id(Long plantingId);

    @Query("""
    SELECT
        COALESCE(SUM(e.amount), 0) AS totalExpenses,
        COALESCE(
            SUM(
                CASE
                    WHEN e.expenseDate >= :startDate
                     AND e.expenseDate <= :endDate
                    THEN e.amount
                    ELSE 0
                END
            ), 0
        ) AS totalExpensesCurrentMonth
    FROM Expense e
    WHERE e.farm.owner.email = :email
      AND e.voided = false
    """)
    ExpenseSummaryProjection getExpenseSummaryByOwnerEmail(
            @Param("email") String email,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query(value = """
    SELECT
        e.category AS category,
        SUM(e.amount) AS expense,
        SUM(SUM(e.amount)) OVER () AS totalAmount
    FROM expenses e
    JOIN farms f ON f.id = e.farm_id
    JOIN users u ON u.id = f.owner_id
    WHERE u.email = :email
      AND e.voided = false
      AND e.expense_date >= :startDate
      AND e.expense_date <= :endDate
    GROUP BY e.category
    """, nativeQuery = true)
    List<ExpenseBreakDownProjection> findExpenseBreakDownByOwnerEmail(
            @Param("email") String email,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
