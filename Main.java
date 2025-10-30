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

    public static void main(String[] args)
    {
    }
}
