package fisei.uta.ec.bookapp;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import androidx.loader.content.Loader;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.CursorLoader;
import androidx.lifecycle.Lifecycle;

import com.google.android.material.snackbar.Snackbar;

import fisei.uta.ec.bookapp.data.DatabaseDescription;

public class DetailFragment extends Fragment implements LoaderManager.LoaderCallbacks<Cursor> {

    public interface DetailFragmentListener {
        void onContactDeleted();
        void onEditContact(Uri contactUri);
    }

    private static final int CONTACT_LOADER = 0;

    private DetailFragmentListener listener;
    private Uri contactUri;

    private TextView nameTextView;
    private TextView phoneTextView;
    private TextView emailTextView;
    private TextView streetTextView;
    private TextView cityTextView;
    private TextView stateTextView;
    private TextView zipTextView;

    private String name, phone, email, street, city, state, zip;
    private CoordinatorLayout coordinatorLayout;

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        listener = (DetailFragmentListener) context;
    }

    @Override
    public void onDetach() {
        super.onDetach();
        listener = null;
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState
    ) {
        super.onCreateView(inflater, container, savedInstanceState);

        Bundle arguments = getArguments();
        if (arguments != null)
            contactUri = arguments.getParcelable(MainActivity.CONTACT_URI);

        View view = inflater.inflate(R.layout.fragment_detail, container, false);
        coordinatorLayout = view.findViewById(R.id.coordinator_layout);

        nameTextView = view.findViewById(R.id.nameTextView);
        phoneTextView = view.findViewById(R.id.phoneTextView);
        emailTextView = view.findViewById(R.id.emailTextView);
        streetTextView = view.findViewById(R.id.streetTextView);
        cityTextView = view.findViewById(R.id.cityTextView);
        stateTextView = view.findViewById(R.id.stateTextView);
        zipTextView = view.findViewById(R.id.zipTextView);

        LoaderManager.getInstance(this).initLoader(CONTACT_LOADER, null, this);

        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.fragment_details_menu, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
                int id = menuItem.getItemId();
                if (id == R.id.action_edit) {
                    listener.onEditContact(contactUri);
                    return true;
                } else if (id == R.id.action_delete) {
                    deleteContact();
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);

        return view;
    }

    private void deleteContact() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.confirm_title)
                .setMessage(R.string.confirm_message)
                .setPositiveButton(R.string.button_delete, (dialog, which) -> {
                    if (contactUri != null) {
                        final ContentValues deletedContact = new ContentValues();
                        deletedContact.put(DatabaseDescription.Contact.COLUMN_NAME, name);
                        deletedContact.put(DatabaseDescription.Contact.COLUMN_PHONE, phone);
                        deletedContact.put(DatabaseDescription.Contact.COLUMN_EMAIL, email);
                        deletedContact.put(DatabaseDescription.Contact.COLUMN_STREET, street);
                        deletedContact.put(DatabaseDescription.Contact.COLUMN_CITY, city);
                        deletedContact.put(DatabaseDescription.Contact.COLUMN_STATE, state);
                        deletedContact.put(DatabaseDescription.Contact.COLUMN_ZIP, zip);

                        int rowsDeleted = requireActivity().getContentResolver().delete(contactUri, null, null);
                        if (rowsDeleted > 0) {
                            showUndoSnackbar(deletedContact);
                        }
                    }
                })
                .setNegativeButton(R.string.button_cancel, null)
                .show();
    }

    private void showUndoSnackbar(ContentValues deletedContact) {
        Snackbar snackbar = Snackbar.make(coordinatorLayout,
                R.string.contact_deleted, Snackbar.LENGTH_LONG);

        snackbar.setAction(R.string.undo, view -> {
            requireActivity().getContentResolver().insert(
                    DatabaseDescription.Contact.CONTENT_URI, deletedContact);
        });

        snackbar.addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar transientBottomBar, int event) {
                if (event != Snackbar.Callback.DISMISS_EVENT_ACTION) {
                    if (listener != null) {
                        listener.onContactDeleted();
                    }
                }
            }
        });
        snackbar.show();
    }

    @Override
    public Loader<Cursor> onCreateLoader(int id, Bundle args) {
        CursorLoader cursorLoader;
        if (id == CONTACT_LOADER) {
            cursorLoader = new CursorLoader(getActivity(),
                    contactUri,
                    null,
                    null,
                    null,
                    null);
        } else {
            cursorLoader = null;
        }

        return cursorLoader;
    }

    @Override
    public void onLoadFinished(Loader<Cursor> loader, Cursor data) {
        if (data != null && data.moveToFirst()) {
            int nameIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_NAME);
            int phoneIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_PHONE);
            int emailIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_EMAIL);
            int streetIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_STREET);
            int cityIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_CITY);
            int stateIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_STATE);
            int zipIndex = data.getColumnIndex(DatabaseDescription.Contact.COLUMN_ZIP);

            name = data.getString(nameIndex);
            phone = data.getString(phoneIndex);
            email = data.getString(emailIndex);
            street = data.getString(streetIndex);
            city = data.getString(cityIndex);
            state = data.getString(stateIndex);
            zip = data.getString(zipIndex);

            nameTextView.setText(name);
            phoneTextView.setText(phone);
            emailTextView.setText(email);
            streetTextView.setText(street);
            cityTextView.setText(city);
            stateTextView.setText(state);
            zipTextView.setText(zip);
        }
    }

    @Override
    public void onLoaderReset(Loader<Cursor> loader) {
        // No action needed
    }
}
