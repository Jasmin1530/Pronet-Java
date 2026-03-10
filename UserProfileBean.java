import java.io.Serializable;
import java.util.Objects;
public class UserProfileBean implements Serializable {
    
    private static final long serialVersionUID = 2L; 

    private int userId;
    private String name;
    private String email;
    private String profession;
    private String skills;
    private int experienceYears;

    public UserProfileBean() {}


    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { 
        this.name = (name != null) ? name.trim() : "Unknown"; 
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { 
        this.email = (email != null) ? email.toLowerCase().trim() : ""; 
    }

    public String getProfession() { return profession; }
    public void setProfession(String profession) { this.profession = profession; }

    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }

    public int getExperienceYears() { return experienceYears; }
    public void setExperienceYears(int experienceYears) {
        if (experienceYears < 0) {
            throw new IllegalArgumentException("Experience years cannot be negative.");
        }
        this.experienceYears = experienceYears;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserProfileBean that = (UserProfileBean) o;
        return userId == that.userId && Objects.equals(email, that.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, email);
    }

    @Override
    public String toString() {
        return String.format("User[ID: %d, Name: %s, Profession: %s]", 
                             userId, name, profession);
    }

}
