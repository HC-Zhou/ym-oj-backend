package com.yimohanser.ojweb.model.enums;

import org.apache.commons.lang3.ObjectUtils;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public interface BaseEnum<T> {
    T getValue();
    String getText();

    /**
     * 获取枚举值列表
     * @param enumClass
     * @return 枚举值列表
     */
    static <E extends Enum<E> & BaseEnum<T>, T> List<T> getValues(Class<E> enumClass) {
        return Arrays.stream(enumClass.getEnumConstants())
                .map(BaseEnum::getValue)
                .collect(Collectors.toList());
    }

    /**
     * 根据枚举值获取枚举
     * @param enumClass
     * @param value
     * @return
     */
    static <E extends Enum<E> & BaseEnum<T>, T> E getEnumByValue(Class<E> enumClass, T value) {
        if (ObjectUtils.isEmpty(value)) {
            return null;
        }
        return Arrays.stream(enumClass.getEnumConstants())
                .filter(item -> item.getValue().equals(value))
                .findFirst()
                .orElse(null);
    }
}
