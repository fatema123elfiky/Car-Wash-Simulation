public class Main {

    public static class Semaphore
    {
        protected int count;

        protected Semaphore()
        {
            count = 0;
        }

        public Semaphore(int count)
        {
            if (count < 0) throw new IllegalArgumentException();
            this.count = count;
        }

        public synchronized void P()
        {
            while (count == 0)
            {
                try
                {
                    wait();
                }
                catch (InterruptedException e)
                {
                    Thread.currentThread().interrupt();
                }
            }
            count--;
        }

        public synchronized void V()
        {
            count++;
            notify();
        }

        public synchronized int getCount()
        {
            return count;
        }
    }
    public class Car implements Runnable {
        private int id;
        private ServiceStation station;



        Car(int id,ServiceStation station){
            this.id = id;
            this.station = station;

        }
        @Override
        public void run() {
            System.out.println("Car: " + id+" arrived");
            try {
                station.empty.P();
                station.mutex.P();
                station.waitingQueue.add(this);
                System.out.println("Car: " + id + " arrived and waiting");
                station.mutex.V();
                station.full.V();

            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        public int getId(){
            return id;
        }

    }




    public static void main(String[] args)
    {
    }
}
