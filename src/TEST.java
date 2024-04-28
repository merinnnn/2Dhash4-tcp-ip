public class TEST {
    public static void main(String[] args) {
        String c = "03ba204e50d126e4674c005e04d82e84c21366780af1f43bd54a37816b6ab340";
        byte[] b = HashID.hexStringToByteArray(c);
        try {
            byte[] t = HashID.computeHashID("45\n");
            byte[] t1 = HashID.computeHashID("merin.muhammad@city.ac.uk: 20000\n");
            int distance = HashID.calculateDistance(t1,t);
            int distance1 = HashID.calculateDistance(t1,b);
            System.out.println(distance1);
            System.out.println(distance);
        }catch (Exception e){
            e.printStackTrace();
        }
    }
}