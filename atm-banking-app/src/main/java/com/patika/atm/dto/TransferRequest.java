package com.patika.atm.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TransferRequest {

    @NotBlank(message = "Alıcı kullanıcı adı zorunludur.")
    @Size(max = 50, message = "Alıcı kullanıcı adı en fazla 50 karakter olabilir.")
    private String targetUsername;

    @NotNull(message = "Tutar zorunludur.")
    @DecimalMin(value = "0.01", message = "Tutar en az 0,01 ₺ olmalıdır.")
    @Digits(integer = 13, fraction = 2, message = "Tutar en fazla 2 ondalık basamak içerebilir.")
    private BigDecimal amount;

    @Size(max = 200, message = "Açıklama en fazla 200 karakter olabilir.")
    private String description;
}
