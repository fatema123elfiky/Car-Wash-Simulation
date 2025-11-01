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
        private String id;
        private ServiceStation station;



        Car(String id,ServiceStation station){
            this.id = id;
            this.station = station;

        }
        @Override
        public void run() {
            System.out.println(id+" arrived");
            try {
                if(station.empty.getCount() == 0 || station.pumps.getCount() == 0){
                    System.out.println(this.id + " arrived and waiting");
                }

                station.empty.P();
                station.mutex.P();
                
                station.waitingQueue.add(this);
    
                station.mutex.V();
                station.full.V();

            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

      public String getId() {
    return id;
    }

    }




    public static void main(String[] args)
    {
    }
}
