// File: WorkRequestApprovalWithStockRequest.java
package com.example.bakimyonetim.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.List;
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkRequestApprovalWithStockRequest {

    @NotBlank(message = "Açıklama boş bırakılamaz.")
    private String aciklama;

    // List of materials used during maintenance
    private List<MaterialUsageRequest> materialsUsed;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MaterialUsageRequest {
        @NotNull(message = "Stok kalemi ID'si boş bırakılamaz.")
        private Long stockItemId;

        @NotNull(message = "Kullanılan miktar boş bırakılamaz.")
        private Integer kullanilanMiktar;
    }
}