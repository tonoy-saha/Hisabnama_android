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

        cardBusiness.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openTab(1);
                }
            }
        });

        if (cardOrders != null) {
            cardOrders.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).showOrders();
                    }
                }
            });
        }

        cardPersonal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openTab(3);
                }
            }
        });

        cardWeather.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getContext(), WeatherActivity.class));
            }
        });

        return view;
    }
}
