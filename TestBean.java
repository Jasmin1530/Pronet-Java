// public class TestBean{
//     public static void main(String[] args){
//         StudentBean student = new StudentBean();
//         student.setRollNo(101);
//         student.setName("Anu");
//         student.setMarks(90);

//         System.out.println("Roll no. : "+student.getRollNo());
//         System.out.println("Name: "+student.getName());
//         System.out.println("Marks: "+student.getMarks());
//     }
// }
import java.util.Scanner;

public class TestBean {
    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        StudentBean student = new StudentBean();

        System.out.print("Enter Roll No: ");
        student.setRollNo(sc.nextInt());

        sc.nextLine();

        System.out.print("Enter Name: ");
        student.setName(sc.nextLine());

        System.out.print("Enter Marks: ");
        student.setMarks(sc.nextInt());

        System.out.println("\nStudent Details: ");
        System.out.println("Roll No: " + student.getRollNo());
        System.out.println("Name: " + student.getName());
        System.out.println("Marks: " + student.getMarks());

        sc.close();
    }
}