package com.labsystem.model;

public class HardwareKit extends LabResource {

    private String kitType;
    private int itemCount;

    public HardwareKit(
        String id,
        String name,
        String location,
        String kitType,
        int itemCount
    ) {
        super(id, name, location);

        this.kitType = kitType;
        this.itemCount = itemCount;
    }

    public String getKitType() {
        return kitType;
    }

    public int getItemCount() {
        return itemCount;
    }

    @Override
    public String toString() {
        return super.toString()
            + String.format(
                " | Kit: %s, Items: %d",
                kitType,
                itemCount
            );
    }

    public void setKitType(String kitType) {
        this.kitType = kitType;
    }

    public void setItemCount(int itemCount) {
        this.itemCount = itemCount;
    }
}
