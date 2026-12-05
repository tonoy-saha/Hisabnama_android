package com.khata.ledger;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.fragment.app.Fragment;

public class HomeFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        LinearLayout cardBusiness = view.findViewById(R.id.cardBusiness);
        LinearLayout cardOrders = view.findViewById(R.id.cardOrders);
        LinearLayout cardPersonal = view.findViewById(R.id.cardPersonal);
        LinearLayout cardWeather = view.findViewById(R.id.cardWeather);
        LinearLayout cardMoreTools = view.findViewById(R.id.cardMoreTools);

        cardBusiness.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openTab(1); // Business Ledger tab
            }
        });

        if (cardOrders != null) {
            cardOrders.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showOrders(); // Orders fragment
                }
            });
        }

        cardPersonal.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openTab(3); // Personal Ledger tab
            }
        });

        cardWeather.setOnClickListener(v -> startActivity(new Intent(getContext(), WeatherActivity.class)));

        if (cardMoreTools != null) {
            cardMoreTools.setOnClickListener(v -> startActivity(new Intent(getContext(), MoreToolsActivity.class)));
        }

        return view;
    }
}
