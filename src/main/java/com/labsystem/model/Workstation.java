package com.labsystem.model;

public class Workstation extends LabResource{

    private String cpuSpec;
    private boolean hasMonitor;

    public Workstation(
        String id,
        String name,
        String location,
        String cpuSpec,
        boolean hasMonitor
    ) {
        super(id, name, location);

        this.cpuSpec = cpuSpec;
        this.hasMonitor = hasMonitor;
    }

    public String getCpuSpec() {
        return cpuSpec;
    }

    public boolean hasMonitor() {
        return hasMonitor;
    }

    @Override
    public String toString() {
        return super.toString()
            + String.format(
                " | CPU: %s, Monitor: %b",
                cpuSpec,
                hasMonitor
            );
    }

    public boolean isHasMonitor() {
        return hasMonitor;
    }

    public void setHasMonitor(boolean hasMonitor) {
        this.hasMonitor = hasMonitor;
    }

    public void setCpuSpec(String cpuSpec) {
        this.cpuSpec = cpuSpec;
    }
    
}
