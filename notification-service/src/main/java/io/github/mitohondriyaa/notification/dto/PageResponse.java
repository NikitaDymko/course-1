package io.github.mitohondriyaa.notification.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Страница результатов для списочных эндпоинтов.
 *
 * <p>Клиент запрашивает {@code ?page=0&size=20} и получает один «кусок»
 * данных вместе с общим количеством элементов.</p>
 *
 * @param content       элементы текущей страницы
 * @param page          номер страницы (с нуля)
 * @param size          запрошенный размер страницы (после ограничения)
 * @param totalElements всего элементов во всей выборке
 * @param totalPages    всего страниц
 */
public record PageResponse<T>(
    List<T> content,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
    /** Преобразует страницу сущностей в страницу DTO. */
    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
            page.getContent().stream().map(mapper).toList(),
            page.getNumber(),
            page.getSize(),
            page.getTotalElements(),
            page.getTotalPages()
        );
    }
}
