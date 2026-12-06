package io.github.mitohondriyaa.inventory.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Страница результатов для списочных эндпоинтов.
 * <p>
 * Клиент запрашивает страницу ({@code ?page=0&size=20}) и получает короткий
 * ответ с метаданными о количестве страниц.
 *
 * @param content       элементы текущей страницы
 * @param page          номер страницы, начиная с 0
 * @param size          размер страницы
 * @param totalElements всего элементов во всех страницах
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
