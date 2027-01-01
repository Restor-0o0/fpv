package org.restor.droneage.energy;

/** A block entity that can accept energy pushed by an adjacent solar panel. */
public interface SolarEnergyReceiver {
    /** Returns the amount accepted. */
    int receiveSolarEnergy(int amount);

    int storedSolarEnergy();
}
