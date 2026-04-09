package fisei.uta.ec.bookapp;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import androidx.loader.content.CursorLoader;
import androidx.loader.content.Loader;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.loader.app.LoaderManager;


import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import fisei.uta.ec.bookapp.data.DatabaseDescription;

public class AddEditFragment extends Fragment implements LoaderManager.LoaderCallbacks<Cursor> {

    public interface AddEditFragmentListener{
        void onAddEditComplete(Uri contactUri);
        void onAddEditCancelled();
    }

    private static final int CONTACT_LOADER = 0;
    private AddEditFragmentListener listener;
    private Uri contactUri;
    private boolean addingNewContact = true;

    private TextInputLayout nameTextInputLayout;
    private TextInputLayout phoneTextInputLayout;
    private TextInputLayout emailTextInputLayout;
    private TextInputLayout streetTextInputLayout;
    private TextInputLayout cityTextInputLayout;
    private TextInputLayout stateTextInputLayout;
    private TextInputLayout zipTextInputLayout;
    private FloatingActionButton saveContactFAB;

    private CoordinatorLayout coordinatorLayout;

    private String normalizedPhone = "";

    // Para rastrear cambios
    private String originalName = "";
    private String originalPhone = "";
    private String originalEmail = "";
    private String originalStreet = "";
    private String originalCity = "";
    private String originalState = "";
    private String originalZip = "";


    @Override
    public void onAttach(Context context){
        super.onAttach(context);
        listener = (AddEditFragmentListener) context;
    }

    @Override
    public void onDetach(){
        super.onDetach();
        listener = null;
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ){

        super.onCreateView(inflater, container, savedInstanceState);

        View view = inflater.inflate(R.layout.fragment_add_edit, container, false);
        coordinatorLayout = view.findViewById(R.id.coordinator_layout);


        nameTextInputLayout = (TextInputLayout) view. findViewById(R.id.nameTextInputLayout);

        nameTextInputLayout. getEditText().addTextChangedListener(nameChangedListener);

        phoneTextInputLayout = (TextInputLayout) view.findViewById(R.id.phoneTextInputLayout);

        emailTextInputLayout = (TextInputLayout) view.findViewById(R.id.emailTextInputLayout);

        streetTextInputLayout = (TextInputLayout) view.findViewById(R.id.streetTextInputLayout);

        cityTextInputLayout = (TextInputLayout) view.findViewById(R.id.cityTextInputLayout);

        stateTextInputLayout = (TextInputLayout) view.findViewById(R.id.stateTextInputLayout);

        zipTextInputLayout = (TextInputLayout) view.findViewById(R.id.zipTextInputLayout);


        saveContactFAB = (FloatingActionButton) view.findViewById(R.id.saveFloatingActionButton);
        saveContactFAB.setOnClickListener(saveContactButtonClicked);
        updateSaveButtonFAB();

        Bundle arguments = getArguments();

        if (arguments != null){
            addingNewContact = false;
            contactUri = arguments.getParcelable(MainActivity.CONTACT_URI);

        }

        if (contactUri != null)
            LoaderManager.getInstance(this).initLoader(CONTACT_LOADER, null, this);

        // Manejar botón de retroceso en el Toolbar
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {}

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                if (menuItem.getItemId() == android.R.id.home) {
                    handleExit();
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);

        // Manejar botón de retroceso del sistema
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleExit();
            }
        });

        return  view;
    }

    private void handleExit() {
        if (hasUnsavedChanges()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.unsaved_changes_title)
                    .setMessage(R.string.unsaved_changes_message)
                    .setPositiveButton(R.string.button_exit_without_saving, (dialog, which) -> {
                        if (listener != null) listener.onAddEditCancelled();
                    })
                    .setNegativeButton(R.string.button_continue_editing, null)
                    .show();
        } else {
            if (listener != null) listener.onAddEditCancelled();
        }
    }

    private boolean hasUnsavedChanges() {
        return !originalName.equals(nameTextInputLayout.getEditText().getText().toString()) ||
                !originalPhone.equals(phoneTextInputLayout.getEditText().getText().toString()) ||
                !originalEmail.equals(emailTextInputLayout.getEditText().getText().toString()) ||
                !originalStreet.equals(streetTextInputLayout.getEditText().getText().toString()) ||
                !originalCity.equals(cityTextInputLayout.getEditText().getText().toString()) ||
                !originalState.equals(stateTextInputLayout.getEditText().getText().toString()) ||
                !originalZip.equals(zipTextInputLayout.getEditText().getText().toString());
    }

    private final TextWatcher nameChangedListener = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {

        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            updateSaveButtonFAB();
        }

        @Override
        public void afterTextChanged(Editable s) {

        }
    };


    private void updateSaveButtonFAB(){
        String input = nameTextInputLayout.getEditText().getText().toString();

        if (input.trim().length() != 0)
            saveContactFAB.show();
        else
            saveContactFAB.hide();
    }

    private final View.OnClickListener saveContactButtonClicked =
            new View.OnClickListener(){
        @Override
                public void onClick(View v){
            ((InputMethodManager) getActivity().getSystemService(
                    Context.INPUT_METHOD_SERVICE
            )).hideSoftInputFromWindow(
                    getView().getWindowToken(), 0
            );
            saveContact();
        }
    };

    private void saveContact(){
        if (!validateFields()) {
            return;
        }

        ContentValues contentValues =  new ContentValues();
        contentValues.put(DatabaseDescription.Contact.COLUMN_NAME,
                nameTextInputLayout.getEditText().getText().toString());

        contentValues.put(DatabaseDescription.Contact.COLUMN_PHONE,
                normalizedPhone);

        contentValues.put(DatabaseDescription.Contact.COLUMN_EMAIL,
                emailTextInputLayout.getEditText().getText().toString());

        contentValues.put(DatabaseDescription.Contact.COLUMN_STREET,
                streetTextInputLayout.getEditText().getText().toString());

        contentValues.put(DatabaseDescription.Contact.COLUMN_CITY,
                cityTextInputLayout.getEditText().getText().toString());

        contentValues.put(DatabaseDescription.Contact.COLUMN_STATE,
                stateTextInputLayout.getEditText().getText().toString());

        contentValues.put(DatabaseDescription.Contact.COLUMN_ZIP,
                zipTextInputLayout.getEditText().getText().toString());

        if (addingNewContact){
            Uri newContactUri = getActivity().getContentResolver().insert(
                    DatabaseDescription.Contact.CONTENT_URI, contentValues
            );

            if(newContactUri != null){

                Snackbar.make(coordinatorLayout, R.string.contact_added, Snackbar.LENGTH_LONG).show();
                listener.onAddEditComplete(newContactUri);
            }
            else {
                Snackbar.make(coordinatorLayout, R.string.contact_not_added, Snackbar.LENGTH_LONG).show();
            }
        }
        else {
            int updateRows = getActivity().getContentResolver().update(
                    contactUri, contentValues, null, null
            );
            if (updateRows >0){
                listener.onAddEditComplete(contactUri);
                Snackbar.make(coordinatorLayout,
                        R.string.contact_updated, Snackbar.LENGTH_LONG).show();
            }
            else{
                Snackbar.make(coordinatorLayout,
                        R.string.contact_not_updated, Snackbar.LENGTH_LONG).show();
            }
        }
    }

    private boolean validateFields() {
        boolean isValid = true;

        String name = nameTextInputLayout.getEditText().getText().toString().trim();
        if (name.isEmpty()) {
            nameTextInputLayout.setError(getString(R.string.error_name));
            isValid = false;
        } else {
            nameTextInputLayout.setError(null);
        }

        String email = emailTextInputLayout.getEditText().getText().toString().trim();
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailTextInputLayout.setError(getString(R.string.error_email));
            isValid = false;
        } else {
            emailTextInputLayout.setError(null);
        }

        String phoneInput = phoneTextInputLayout.getEditText().getText().toString();
        normalizedPhone = phoneInput.replaceAll("[\\s-]", "");
        if (normalizedPhone.length() != 10 || !normalizedPhone.matches("\\d+")) {
            phoneTextInputLayout.setError(getString(R.string.error_phone));
            isValid = false;
        } else {
            phoneTextInputLayout.setError(null);
        }

        String zip = zipTextInputLayout.getEditText().getText().toString().trim();
        if (zip.length() != 5 || !zip.matches("\\d+")) {
            zipTextInputLayout.setError(getString(R.string.error_zip));
            isValid = false;
        } else {
            zipTextInputLayout.setError(null);
        }

        return isValid;
    }

    @Override
    public Loader<Cursor> onCreateLoader(int id, Bundle args){
        switch (id){
            case CONTACT_LOADER:
                return  new CursorLoader(getActivity(), contactUri, null, null, null, null);
            default:
                return null;
        }
    }

    @Override
    public void onLoadFinished(Loader<Cursor> loader, Cursor data){
        if (data != null && data.moveToFirst()){
            int nameIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_NAME);
            int phoneIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_PHONE);
            int emailIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_EMAIL);
            int streetIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_STREET);
            int cityIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_CITY);
            int stateIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_STATE);
            int zipIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_ZIP);

            originalName = data.getString(nameIndex);
            originalPhone = data.getString(phoneIndex);
            originalEmail = data.getString(emailIndex);
            originalStreet = data.getString(streetIndex);
            originalCity = data.getString(cityIndex);
            originalState = data.getString(stateIndex);
            originalZip = data.getString(zipIndex);

            nameTextInputLayout.getEditText().setText(originalName);
            phoneTextInputLayout.getEditText().setText(originalPhone);
            emailTextInputLayout.getEditText().setText(originalEmail);
            streetTextInputLayout.getEditText().setText(originalStreet);
            cityTextInputLayout.getEditText().setText(originalCity);
            stateTextInputLayout.getEditText().setText(originalState);
            zipTextInputLayout.getEditText().setText(originalZip);

            updateSaveButtonFAB();
        }

    }

    @Override
    public void onLoaderReset(Loader<Cursor> loader){}


}
