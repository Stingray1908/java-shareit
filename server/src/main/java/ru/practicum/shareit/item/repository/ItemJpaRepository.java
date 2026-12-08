package ru.practicum.shareit.item.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.shareit.item.Item;

import java.util.List;

/**
 * Репозиторий для работы с сущностями Item (вещи) в системе ShareIt.
 *
 * <p>Основные сценарии использования:</p>
 * <ul>
 *   <li>Поиск вещей, привязанных к запросу (ItemRequest)</li>
 *   <li>Поиск доступных вещей по текстовому запросу</li>
 *   <li>Загрузка вещи с датами бронирований и комментариями</li>
 *   <li>Загрузка вещей владельца с датами бронирований</li>
 * </ul>
 */
public interface ItemJpaRepository extends JpaRepository<Item, Long> {

    /**
     * Находит все вещи, связанные с определённым запросом (ItemRequest).
     *
     * @param id идентификатор запроса (ItemRequest)
     * @return список вещей, привязанных к запросу
     */
    List<Item> findByRequestId(Long id);

    /**
     * Выполняет поиск доступных вещей (available = true) по текстовой строке.
     * Поиск осуществляется по полям name и description с игнорированием регистра.
     * Результаты сортируются по имени (возрастание), затем по ID (убывание).
     *
     * @param text поисковый запрос (подстрока для поиска в name/description)
     * @return отсортированный список подходящих доступных вещей
     */
    @Query("SELECT i FROM Item i WHERE i.available = true "
            + "AND (LOWER(i.name) LIKE LOWER(CONCAT('%', :text, '%')) "
            + "OR LOWER(i.description) LIKE LOWER(CONCAT('%', :text, '%'))) "
            + "ORDER BY i.name ASC, i.id DESC")
    List<Item> searchItems(@Param("text") String text);

    /**
     * Получает вещь по ID с датами ближайшего и последнего бронирования и комментариями.
     * Возвращает массив объектов, где:
     * <ul>
     *   <li>[0] — сущность Item</li>
     *   <li>[1] — дата последнего бронирования (MAX(end) до текущего момента)</li>
     *   <li>[2] — дата следующего бронирования (MIN(start) после текущего момента)</li>
     * </ul>
     * Комментарии загружаются через LEFT JOIN FETCH (защита от N+1).
     * Учитываются только бронирования со статусами из параметра statuses.
     *
     * @param itemId   идентификатор вещи
     * @param statuses список статусов бронирований для учёта
     * @return список массивов объектов (может быть пустым)
     */
    @Query("SELECT i, " +
            "(SELECT MAX(b1.end) FROM Booking b1 WHERE b1.item = i AND b1.end < CURRENT_TIMESTAMP AND b1.status IN :statuses), " +
            "(SELECT MIN(b2.start) FROM Booking b2 WHERE b2.item = i AND b2.start > CURRENT_TIMESTAMP AND b2.status IN :statuses) " +
            "FROM Item i " +
            "LEFT JOIN FETCH i.comments c " +
            "WHERE i.id = :itemId")
    List<Object[]> findItemWithBookingDatesAndCommentsById(
            @Param("itemId") Long itemId,
            @Param("statuses") List<String> statuses);

    /**
     * Получает вещи владельца с датами ближайшего и последнего бронирования для каждой вещи.
     * Формат результата аналогичен findItemWithBookingDatesAndCommentsById, но без комментариев.
     * Результаты сортируются по ID вещи (возрастание).
     *
     * @param ownerId  идентификатор владельца вещей
     * @param statuses список статусов бронирований для учёта
     * @return список массивов объектов с вещами и датами их бронирований
     */
    @Query("SELECT i, " +
            "(SELECT MAX(b1.end) FROM Booking b1 WHERE b1.item = i AND b1.end < CURRENT_TIMESTAMP AND b1.status IN :statuses), " +
            "(SELECT MIN(b2.start) FROM Booking b2 WHERE b2.item = i AND b2.start > CURRENT_TIMESTAMP AND b2.status IN :statuses) " +
            "FROM Item i " +
            "WHERE i.owner.id = :ownerId " +
            "ORDER BY i.id")
    List<Object[]> findItemsWithBookingDatesOnlyByOwnerId(
            @Param("ownerId") Long ownerId,
            @Param("statuses") List<String> statuses);
}
