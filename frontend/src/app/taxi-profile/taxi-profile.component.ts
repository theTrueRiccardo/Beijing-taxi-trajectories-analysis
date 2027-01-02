import { TaxiProfile } from './../taxi-profile';
import { Component, OnInit } from '@angular/core';
import { FormControl, FormGroup } from '@angular/forms';
import { TaxiProfileService } from '../taxi-profile.service';
import { HttpErrorResponse } from '@angular/common/http';
import * as am4core from '@amcharts/amcharts4/core';
import * as am4charts from '@amcharts/amcharts4/charts';
import am4themes_animated from '@amcharts/amcharts4/themes/animated';
import { Coordinate } from '../coordinate';


@Component({
  selector: 'app-taxi-profile',
  templateUrl: './taxi-profile.component.html',
  styleUrls: ['./taxi-profile.component.css']
})
export class TaxiProfileComponent implements OnInit {
  id: Number = 0;
   formData: FormGroup =  new FormGroup({
    id : new FormControl,
 });
  totalDetectionsLabel = ""
  profile: TaxiProfile | undefined;

  constructor(private profileService : TaxiProfileService) { }

  ngOnInit(): void {
    document.getElementById("loading")!.style.display = 'none';
    this.formData = new FormGroup({
      id : new FormControl,
   });
  }

  onClickSubmit(data: any) {
    document.getElementById("loading")!.style.display = 'block';
    this.id = data.id;
    console.log(this.id)
    this.getProfile();

  }

  visible =[true,false,false,false,false,false,false]

  setVisible(num : any){
    this.visible = [false,false,false,false,false,false,false]
    console.log(num)
    this.visible[num] = true
  }



  public getProfile(): void{
    this.profileService.getProfile(this.id).subscribe(
      (response: TaxiProfile) => {
        this.profile = response;

        this.totalDetectionsLabel= "Totale rilevazioni: "+this.profile.rilevazioniTotali
        this.drawDayNight();
        this.drawActivityTime();
        this.drawTimeSlots();
        this.drawPointsOfInterest()
        this.drawRoute(0);
        this.drawRoute(1);
        this.drawRoute(2);
        this.drawRoute(3);
        this.drawRoute(4);
        this.drawRoute(5);
        this.drawRoute(6);

      },
      (error : HttpErrorResponse) => {
        alert(error.message);
      }
    )
  }

  drawDayNight(){
    am4core.useTheme(am4themes_animated);
    let dayDetections = this.profile?.rilevazioniGiorno
    let nightDetections = this.profile?.rilevazioniNotte
     document.getElementById("loading")!.style.display = 'none';
     document.getElementById("points")!.style.display = 'block';
    let chart = am4core.create("chartdiv", am4charts.PieChart);
    chart.data = [ {
      "slot": "Giorno",
      "detections": dayDetections
    },{
      "slot": "Notte",
      "detections": nightDetections
    }
    ];
    let pieSeries = chart.series.push(new am4charts.PieSeries());
    pieSeries.dataFields.value = "detections";
    pieSeries.dataFields.category = "slot";
    pieSeries.slices.template.stroke = am4core.color("#fff");
    pieSeries.slices.template.strokeOpacity = 1;
    pieSeries.hiddenState.properties.opacity = 1;
    pieSeries.hiddenState.properties.endAngle = -90;
    pieSeries.hiddenState.properties.startAngle = -90;
    chart.hiddenState.properties.radius = am4core.percent(0);
  }

  drawActivityTime(){
    am4core.useTheme(am4themes_animated);

    let chart = am4core.create("chartdiv1", am4charts.PieChart);
    chart.hiddenState.properties.opacity = 0; // this creates initial fade-in


    chart.data = [ {
      "time": "Attivo",
      "detections": this.profile?.tempoAttivo
    },{
      "time": "Fermo",
      "detections": this.profile?.tempoFermo
    }
    ];
    let series = chart.series.push(new am4charts.PieSeries());
    series.dataFields.value = "detections";
    series.dataFields.radiusValue = "detections";
    series.dataFields.category = "time";
    series.slices.template.cornerRadius = 6;
    series.colors.step = 3;
    series.hiddenState.properties.endAngle = -90;
    chart.legend = new am4charts.Legend();
  }

  drawTimeSlots(){
    am4core.useTheme(am4themes_animated);

    let chart = am4core.create("chartdiv2", am4charts.PieChart);
    chart.hiddenState.properties.opacity = 0; // this creates initial fade-in


    chart.data = [ {
      "slot": "Notte",
      "detections": this.profile?.numeroRilevazioniPerFasciaOraria?.[0][1]
    },{
      "slot": "Sera",
      "detections": this.profile?.numeroRilevazioniPerFasciaOraria?.[1][1]
    }
    ,{
      "slot": "Giorno",
      "detections": this.profile?.numeroRilevazioniPerFasciaOraria?.[2][1]
    }
    ,{
      "slot": "Pomeriggio",
      "detections": this.profile?.numeroRilevazioniPerFasciaOraria?.[3][1]
    }
    ];
    let series = chart.series.push(new am4charts.PieSeries());
    series.dataFields.value = "detections";
    series.dataFields.radiusValue = "detections";
    series.dataFields.category = "slot";
    series.slices.template.cornerRadius = 6;
    series.colors.step = 3;
    series.hiddenState.properties.endAngle = -90;
    chart.legend = new am4charts.Legend();
  }

// most displayed value
  drawRoute(day : any){
    am4core.useTheme(am4themes_animated);
    // Themes end
    let dayRoute  = this.profile?.percorso[parseInt(day)][1]

    // Create chart instance
    let chart = am4core.create("chartdivs"+day, am4charts.XYChart);
    console.log(day)

    dayRoute?.forEach(function (value)
      {chart.data.push({
        "x": value.longitudine,
        "ay": value.latitudine,
        "aValue": 1
      })})


    // Add data


    // Create axes
    let xAxis = chart.xAxes.push(new am4charts.ValueAxis());
    xAxis.renderer.minGridDistance = 40;

    // Create value axis
    let yAxis = chart.yAxes.push(new am4charts.ValueAxis());

    // Create series
    let series1 = chart.series.push(new am4charts.LineSeries());
    series1.dataFields.valueX = "x";
    series1.dataFields.valueY = "ay";
    series1.dataFields.value = "aValue";
    series1.strokeWidth = 2;

    let bullet1 = series1.bullets.push(new am4charts.CircleBullet());
    series1.heatRules.push({
      target: bullet1.circle,
      min: 5,
      max: 20,
      property: "radius"
    });

    bullet1.tooltipText = "{valueX} x {valueY}";



    //scrollbars
    chart.scrollbarX = new am4core.Scrollbar();
    chart.scrollbarY = new am4core.Scrollbar();
  }

  drawPointsOfInterest(){
    am4core.useTheme(am4themes_animated);
    let chart = am4core.create("chart", am4charts.XYChart);
    chart.scrollbarX = new am4core.Scrollbar();

    let places  = this.profile?.visite

    places?.forEach(function (value)
        { if(value[0] != "Altro"){
          chart.data.push({
          "category": value[0],
          "value": value[1],
        })}
      })



    console.log(chart.data)


    let categoryAxis = chart.xAxes.push(new am4charts.CategoryAxis());
    categoryAxis.dataFields.category = "category";
    categoryAxis.renderer.grid.template.location = 0;
    categoryAxis.renderer.minGridDistance = 30;
    categoryAxis.renderer.labels.template.horizontalCenter = "right";
    categoryAxis.renderer.labels.template.verticalCenter = "middle";
    categoryAxis.renderer.labels.template.rotation = 0;
    categoryAxis.tooltip!.disabled = true;
    categoryAxis.renderer.minHeight = 110;

    let valueAxis = chart.yAxes.push(new am4charts.ValueAxis());
    valueAxis.renderer.minWidth = 50;

    // Create series
    let series = chart.series.push(new am4charts.ColumnSeries());
    series.sequencedInterpolation = true;
    series.dataFields.valueY = "value";
    series.dataFields.categoryX = "category";
    series.tooltipText = "{valueY}";
    series.columns.template.strokeWidth = 0;

    series.tooltip!.pointerOrientation = "vertical";

    series.columns.template.column.cornerRadiusTopLeft = 10;
    series.columns.template.column.cornerRadiusTopRight = 10;
    series.columns.template.column.fillOpacity = 0.8;

    // on hover, make corner radiuses bigger
    let hoverState = series.columns.template.column.states.create("hover");
    hoverState.properties.cornerRadiusTopLeft = 0;
    hoverState.properties.cornerRadiusTopRight = 0;
    hoverState.properties.fillOpacity = 1;

    chart.cursor = new am4charts.XYCursor();

    series.columns.template.adapter.add("fill", function(fill, target) {
      return chart.colors.getIndex(target.dataItem!.index);
    });

  }


  }
