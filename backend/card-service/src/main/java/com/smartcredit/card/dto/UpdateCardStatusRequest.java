package com.smartcredit.card.dto;

import com.smartcredit.card.model.CardStatus;
import jakarta.validation.constraints.NotNull;

public class UpdateCardStatusRequest {

    @NotNull(message = "cardStatus is required")
    private CardStatus cardStatus;

    public UpdateCardStatusRequest() {
    }

    public UpdateCardStatusRequest(CardStatus cardStatus) {
        this.cardStatus = cardStatus;
    }

    public CardStatus getCardStatus() {
        return cardStatus;
    }

    public void setCardStatus(CardStatus cardStatus) {
        this.cardStatus = cardStatus;
    }
}
