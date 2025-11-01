import java.util.Random;

public class Pump implements Runnable {

    private int id;
    private ServiceStation station;
    private Random rand;

    public Pump(int id, ServiceStation station) {
        this.id = id;
        this.station = station;
        this.rand = new Random();
    }

    @Override
    public void run() {
        while (station.carsServicedCount.get() < station.totalCars) {
            Car c;
            try {
                station.full.P();
                station.mutex.P();
                c = station.waitingQueue.remove(0);
                station.mutex.V();
                station.empty.V();

                if (c == null) {
                    continue;
                }

                System.out.println("Pump " + id + ": " + c.getName() + " Occupied");
                station.pumps.P();
                System.out.println("Pump " + id + ": " + c.getName() + " login");
                System.out.println("Pump " + id + ": " + c.getName() + " begins service at Bay " + id);
                Thread.sleep(rand.nextInt(2000) + 1000);
                System.out.println("Pump " + id + ": " + c.getName() + " finishes service");
                station.pumps.V();
                System.out.println("Pump " + id + ": Bay " + id + " is free");
                station.carsServicedCount.incrementAndGet();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
