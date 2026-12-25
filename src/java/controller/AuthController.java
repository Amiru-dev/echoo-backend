package controller;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import entity.User;
import entity.Status;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import javax.servlet.annotation.MultipartConfig;
import org.hibernate.Criteria;
import org.hibernate.Session;
import org.hibernate.criterion.Restrictions;
import util.HibernateUtil;

@MultipartConfig
@WebServlet(name = "AuthController", urlPatterns = {"/AuthController"})
public class AuthController extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {

        String countryCode = request.getParameter("countryCode");
        String contactNo = request.getParameter("contactNo");

        Gson gson = new Gson();
        JsonObject responseObject = new JsonObject();
        responseObject.addProperty("status", false); // Default to false

        if (countryCode == null || countryCode.isEmpty()) {
            responseObject.addProperty("message", "Country code is required");
            System.out.println(countryCode);
        } else if (contactNo == null || contactNo.isEmpty()) {
            responseObject.addProperty("message", "Contact number is required");
        } else {
            Session s = HibernateUtil.getSessionFactory().openSession();
            try {

                Criteria criteria = s.createCriteria(User.class);
                criteria.add(Restrictions.eq("countryCode", countryCode));
                criteria.add(Restrictions.eq("contactNo", contactNo));
                User user = (User) criteria.uniqueResult();

                if (user == null) {
                    // User not found
                    responseObject.addProperty("message", "No account found with this phone number. Please sign up first.");
                } else {

                    responseObject.addProperty("status", true);
                    responseObject.addProperty("userId", user.getId());
                    responseObject.addProperty("message", "Sign in successful");

                    JsonObject userObject = new JsonObject();
                    userObject.addProperty("id", user.getId());
                    userObject.addProperty("firstName", user.getFirstName());
                    userObject.addProperty("lastName", user.getLastName());
                    userObject.addProperty("contactNo", user.getContactNo());
                    userObject.addProperty("countryCode", user.getCountryCode());
                    userObject.addProperty("status", user.getStatus().name()); // Use .name() for enum

                    responseObject.add("user", userObject);
                }
            } catch (Exception e) {
                // Handle database or other exceptions
                responseObject.addProperty("message", "Server error occurred. Please try again.");
                e.printStackTrace(); // Log the error for debugging
            } finally {
                s.close();
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(responseObject));
    }
}
