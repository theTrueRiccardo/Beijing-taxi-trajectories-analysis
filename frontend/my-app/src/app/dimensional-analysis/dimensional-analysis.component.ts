import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { DimensionalAnalysisService } from '../dimensional-analysis.service';
import * as am4core from '@amcharts/amcharts4/core';
import * as am4charts from '@amcharts/amcharts4/charts';
import am4themes_animated from '@amcharts/amcharts4/themes/animated';

@Component({
  selector: 'app-dimensional-analysis',
  templateUrl: './dimensional-analysis.component.html',
  styleUrls: ['./dimensional-analysis.component.css']
})
export class DimensionalAnalysisComponent implements OnInit {

  data : JSON | undefined;
  parameter : String = ""
  constructor(private analysisService : DimensionalAnalysisService) { }
  check : number = 0

  ngOnInit(): void {
    document.getElementById("loading")!.style.display = 'none';
		var list1 = document.getElementById('firstList');

		list1!.appendChild(new Option('--Select--', ''));
		list1!.appendChild(new Option('data', 'data'));
    list1!.appendChild(new Option('ora', 'ora'));
    list1!.appendChild(new Option('latitudine', 'latitudine'));
    list1!.appendChild(new Option('longitudine', 'longitudine'));
  }

   getOptions(){
    var list1 = (document.getElementById('firstList')  as HTMLSelectElement);
    var list2 = (document.getElementById("secondList") as HTMLSelectElement) ;
    var list1SelectedValue = list1?.options[list1.selectedIndex].value;

    if (list1SelectedValue=='data')
          {

      list2.options.length=0;
      list2.options[0] = new Option('Default', '-1');



    }
    else if (list1SelectedValue=='ora')
          {

      list2.options.length=0;
      list2.options[0] = new Option('12 ore', '12');
      list2.options[1] = new Option('6 ore', '6');
      list2.options[2] = new Option('4 ore', '4');


    }

    else if (list1SelectedValue=='latitudine')
          {

      list2.options.length=0;
      list2.options[0] = new Option('1', '1');
      list2.options[1] = new Option('2', '2');
      list2.options[2] = new Option('3', '3');


    }

    else if (list1SelectedValue=='longitudine')
          {
      list2.options.length=0;
      list2.options[0] = new Option('1', '1');
      list2.options[1] = new Option('0.5', '0.5');
    }
}








  onClickSubmit(parameter: String, range:String ) {
    document.getElementById("loading")!.style.display = 'block';
    this.getAnalysis(parameter,range)
   }

   showPage(){
    console.log(0)
   }

   public getAnalysis(dimension : String, scale : String): void{
    this.analysisService.getAnalysis(dimension,scale).subscribe(
      (response: JSON ) => {
        this.data = response;
        console.log(this.data)
        this.drawChart(response)
        this.check= 1
      },
      (error : HttpErrorResponse) => {
        alert(error.message);
      }
    )
  }

  drawChart( response: JSON ){
        am4core.useTheme(am4themes_animated);
        let chart = am4core.create("chartdiv", am4charts.XYChart);
        chart.scrollbarX = new am4core.Scrollbar();

        document.getElementById("loading")!.style.display = 'none';


        let r  : String = JSON.stringify(response)
        console.log(r)

        let parameters: String[] = r.split(",",7)
        console.log(parameters)
        let param : String[] = []
        let value : Number[] = []

        for(let i = 0 ; i < parameters.length ; i++) {
          let x = parameters[i].lastIndexOf(":")
          let y = parameters[i].indexOf("(")
          let z = parameters[i].indexOf(")")
          value.push(parseInt(parameters[i].substring(x+1)))
          param.push(parameters[i].substring(y+1,z))
        }

        console.log(param);
        console.log(value)

          let k = 0
          for( k = 0 ; k < param.length  ; k ++){
            chart.data.push({
               "category" : param[k],
               "value": value[k]
            })
          }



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
    // Cursor

  }


}
