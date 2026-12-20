package com.smartanimals.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class BarterData {

    private final UUID playerUUID;
    private final UUID piglinUUID;

    private boolean discountActive;

    private int discountPercent;

    private double discountRoll;

    private int extraOfferCount;

    private final List<String> bonusRewardIds =
            new ArrayList<>();

    private long openTick;

    private boolean closed;

    private boolean dirty;

    public BarterData(
            UUID playerUUID,
            UUID piglinUUID
    ) {

        this.playerUUID =
                playerUUID;

        this.piglinUUID =
                piglinUUID;
    }

    public UUID getPlayerUUID() {

        return playerUUID;
    }

    public UUID getPiglinUUID() {

        return piglinUUID;
    }

    public boolean isDiscountActive() {

        return discountActive;
    }

    public void setDiscountActive(boolean active) {

        this.discountActive = active;
    }

    public int getDiscountPercent() {

        return discountPercent;
    }

    public void setDiscountPercent(int percent) {

        this.discountPercent =
                Math.max(
                        0,
                        Math.min(
                                100,
                                percent
                        )
                );
    }

    public double getDiscountRoll() {
        return discountRoll;
    }

    public void setDiscountRoll(double discountRoll) {
        this.discountRoll = Double.isFinite(discountRoll)
                ? Math.max(0.0D, Math.min(Math.nextDown(1.0D), discountRoll))
                : 1.0D;
    }

    public int getExtraOfferCount() {

        return extraOfferCount;
    }

    public void setExtraOfferCount(int count) {

        this.extraOfferCount =
                Math.max(
                        0,
                        Math.min(
                                2,
                                count
                        )
                );
    }

    public List<String> getBonusRewardIds() {

        return bonusRewardIds;
    }

    public void clearBonusOffers() {

        bonusRewardIds.clear();
    }

    public void addBonusRewardId(
            String id
    ) {

        bonusRewardIds.add(id);
    }

    public void restoreBonusOffers(
            int count,
            List<String> rewardIds
    ) {
        clearBonusOffers();
        setExtraOfferCount(count);
        if (rewardIds != null) {
            for (int i = 0; i < rewardIds.size() && i < 2; i++) {
                bonusRewardIds.add(rewardIds.get(i));
            }
        }
    }

    public long getOpenTick() {

        return openTick;
    }

    public void setOpenTick(long tick) {

        this.openTick = tick;
    }

    public boolean isClosed() {

        return closed;
    }

    public void setClosed(boolean closed) {

        this.closed = closed;
    }

    public boolean isDirty() {

        return dirty;
    }

    public void setDirty(boolean dirty) {

        this.dirty = dirty;
    }

    public void markDirty() {

        this.dirty = true;
    }

    public int totalOfferCount() {

        return PiglinTrading.BASE_OFFERS
                + extraOfferCount;
    }

}

