package com.labsystem.model;

public abstract class LabResource {

    private String id;
    private String name;
    private ResourceStatus status;
    private String location;

    public LabResource(String id, String name, String location) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.status = ResourceStatus.AVAILABLE;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    public void setStatus(ResourceStatus status) {
        this.status = status;
    }

    public String getLocation() {
        return location;
    }

    @Override
    public String toString() {
        return String.format(
            "[%s] %s - %s (%s)",
            id, name, status, location
        );
    }
}