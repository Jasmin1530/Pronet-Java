import java.util.Scanner;

public class TestUserProfile
{
    public static void main(String[] args)
    {
        Scanner sc = new Scanner(System.in);

        UserProfileBean user = new UserProfileBean();

        System.out.println("Enter User ID:");
        user.setUserId(sc.nextInt());
        sc.nextLine();

        System.out.println("Enter Name:");
        user.setName(sc.nextLine());

        System.out.println("Enter Email:");
        user.setEmail(sc.nextLine());

        System.out.println("Enter Profession:");
        user.setProfession(sc.nextLine());

        System.out.println("Enter Skills:");
        user.setSkills(sc.nextLine());

        System.out.println("Enter Years of Experience:");
        user.setExperienceYears(sc.nextInt());

        System.out.println("\n----- ProNet User Profile -----");
        System.out.println("User ID: " + user.getUserId());
        System.out.println("Name: " + user.getName());
        System.out.println("Email: " + user.getEmail());
        System.out.println("Profession: " + user.getProfession());
        System.out.println("Skills: " + user.getSkills());
        System.out.println("Experience: " + user.getExperienceYears() + " years");
    }
}